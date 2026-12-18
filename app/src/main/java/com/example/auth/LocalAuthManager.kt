package com.example.auth

import android.content.Context
import com.example.data.local.AnnivDao
import com.example.data.local.LocalAccountEntity
import com.example.data.model.BirthdayConstants
import com.example.data.model.BirthdayDateUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class AuthMethod(val code: String, val labelFr: String) {
    PHONE("PHONE", "Téléphone"),
    EMAIL("EMAIL", "E-mail");

    companion object {
        fun fromCode(raw: String?): AuthMethod =
            entries.firstOrNull { it.code == raw } ?: PHONE
    }
}

data class LocalUserSession(
    val userId: String,
    val identifier: String,
    val identifierType: AuthMethod,
    val displayName: String,
    val birthDay: Int,
    val birthMonth: Int,
    val birthYear: Int,
)

class LocalAuthManager(
    context: Context,
    private val dao: AnnivDao,
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _session = MutableStateFlow(readSavedSession())
    val session: StateFlow<LocalUserSession?> = _session.asStateFlow()

    suspend fun registerAccount(
        method: AuthMethod,
        rawIdentifier: String,
        password: String,
        displayName: String,
        birthDay: Int = 1,
        birthMonth: Int = 1,
        birthYear: Int = 0,
    ): Result<LocalUserSession> = withContext(Dispatchers.IO) {
        try {
            val cleanName = displayName.trim().take(80)
            require(cleanName.length >= 2) {
                "Veuillez saisir votre nom complet (2 caractères minimum)."
            }
            val normalizedId = normalizeAndValidateIdentifier(method, rawIdentifier)
            require(password.length >= 6) {
                "Le mot de passe doit contenir au moins 6 caractères."
            }

            val existing = dao.findAccountByIdentifier(normalizedId)
            require(existing == null) {
                when (method) {
                    AuthMethod.PHONE -> "Un compte existe déjà avec ce numéro de téléphone."
                    AuthMethod.EMAIL -> "Un compte existe déjà avec cette adresse e-mail."
                }
            }

            val salt = PasswordHasher.generateSaltHex()
            val hash = PasswordHasher.hashPassword(password, salt)
            val userId = UUID.randomUUID().toString()
            val entity = LocalAccountEntity(
                userId = userId,
                identifier = normalizedId,
                identifierType = method.code,
                displayName = cleanName,
                birthDay = birthDay,
                birthMonth = birthMonth,
                birthYear = birthYear,
                passwordHash = hash,
                passwordSalt = salt,
                createdAtMillis = System.currentTimeMillis()
            )
            dao.insertAccount(entity)

            val newSession = LocalUserSession(
                userId = userId,
                identifier = normalizedId,
                identifierType = method,
                displayName = cleanName,
                birthDay = birthDay,
                birthMonth = birthMonth,
                birthYear = birthYear
            )
            persistSession(newSession)
            _session.value = newSession
            Result.success(newSession)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signIn(
        method: AuthMethod,
        rawIdentifier: String,
        password: String,
    ): Result<LocalUserSession> = withContext(Dispatchers.IO) {
        try {
            val normalizedId = normalizeAndValidateIdentifier(method, rawIdentifier)
            require(password.isNotEmpty()) { "Veuillez saisir votre mot de passe." }

            val account = dao.findAccountByIdentifier(normalizedId)
                ?: throw IllegalArgumentException("Aucun compte trouvé pour cet identifiant.")

            val valid = PasswordHasher.verifyPassword(
                password = password,
                saltHex = account.passwordSalt,
                expectedHashHex = account.passwordHash
            )
            require(valid) { "Mot de passe incorrect." }

            val restored = LocalUserSession(
                userId = account.userId,
                identifier = account.identifier,
                identifierType = AuthMethod.fromCode(account.identifierType),
                displayName = account.displayName,
                birthDay = account.birthDay,
                birthMonth = account.birthMonth,
                birthYear = account.birthYear
            )
            persistSession(restored)
            _session.value = restored
            Result.success(restored)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun changePassword(
        userId: String,
        currentPassword: String,
        newPassword: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            require(currentPassword.isNotEmpty()) { "Veuillez saisir votre mot de passe actuel." }
            require(newPassword.length >= 6) {
                "Le nouveau mot de passe doit contenir au moins 6 caractères."
            }
            require(newPassword != currentPassword) {
                "Le nouveau mot de passe doit être différent de l'actuel."
            }

            val account = dao.findAccountById(userId)
                ?: throw IllegalStateException("Compte introuvable.")
            val valid = PasswordHasher.verifyPassword(
                password = currentPassword,
                saltHex = account.passwordSalt,
                expectedHashHex = account.passwordHash
            )
            require(valid) { "Mot de passe actuel incorrect." }

            val newSalt = PasswordHasher.generateSaltHex()
            val newHash = PasswordHasher.hashPassword(newPassword, newSalt)
            dao.updateAccountPassword(userId, newHash, newSalt)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAccount(
        userId: String,
        password: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            require(password.isNotEmpty()) {
                "Veuillez saisir votre mot de passe pour confirmer la suppression."
            }
            val account = dao.findAccountById(userId)
                ?: throw IllegalStateException("Compte introuvable.")
            val valid = PasswordHasher.verifyPassword(
                password = password,
                saltHex = account.passwordSalt,
                expectedHashHex = account.passwordHash
            )
            require(valid) { "Mot de passe incorrect." }

            dao.deleteAllUserWorkspaceAndAccount(userId)
            prefs.edit().clear().apply()
            _session.value = null
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun signOut() {
        prefs.edit().clear().apply()
        _session.value = null
    }

    private fun readSavedSession(): LocalUserSession? {
        val uid = prefs.getString(KEY_USER_ID, null) ?: return null
        val id = prefs.getString(KEY_IDENTIFIER, null) ?: return null
        val type = AuthMethod.fromCode(prefs.getString(KEY_IDENTIFIER_TYPE, AuthMethod.PHONE.code))
        val name = prefs.getString(KEY_DISPLAY_NAME, "") ?: ""
        val day = prefs.getInt(KEY_BIRTH_DAY, 1)
        val month = prefs.getInt(KEY_BIRTH_MONTH, 1)
        val year = prefs.getInt(KEY_BIRTH_YEAR, 1990)
        return LocalUserSession(
            userId = uid,
            identifier = id,
            identifierType = type,
            displayName = name,
            birthDay = day,
            birthMonth = month,
            birthYear = year
        )
    }

    private fun persistSession(session: LocalUserSession) {
        prefs.edit()
            .putString(KEY_USER_ID, session.userId)
            .putString(KEY_IDENTIFIER, session.identifier)
            .putString(KEY_IDENTIFIER_TYPE, session.identifierType.code)
            .putString(KEY_DISPLAY_NAME, session.displayName)
            .putInt(KEY_BIRTH_DAY, session.birthDay)
            .putInt(KEY_BIRTH_MONTH, session.birthMonth)
            .putInt(KEY_BIRTH_YEAR, session.birthYear)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "annivequipe_local_session"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_IDENTIFIER = "identifier"
        private const val KEY_IDENTIFIER_TYPE = "identifier_type"
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_BIRTH_DAY = "birth_day"
        private const val KEY_BIRTH_MONTH = "birth_month"
        private const val KEY_BIRTH_YEAR = "birth_year"

        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        private val PHONE_REGEX = Regex("^\\+?[0-9]{8,15}$")

        fun normalizeAndValidateIdentifier(method: AuthMethod, raw: String): String =
            when (method) {
                AuthMethod.EMAIL -> {
                    val clean = raw.trim().lowercase(Locale.ROOT)
                    require(EMAIL_REGEX.matches(clean)) {
                        "Veuillez saisir une adresse e-mail valide (ex. nom@entreprise.fr)."
                    }
                    clean
                }
                AuthMethod.PHONE -> {
                    val clean = raw.trim().replace(Regex("[\\s.\\-()]"), "")
                    require(PHONE_REGEX.matches(clean)) {
                        "Veuillez saisir un numéro de téléphone valide (8 à 15 chiffres, ex. +33612345678)."
                    }
                    clean
                }
            }
    }
}

internal object PasswordHasher {
    private const val ITERATIONS = 31_000
    private const val KEY_LENGTH_BITS = 256
    private val random = SecureRandom()

    fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return bytes.toHex()
    }

    fun hashPassword(password: String, saltHex: String): String {
        val salt = saltHex.hexToBytes()
        val derived = try {
            val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
        } catch (_: Exception) {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(salt)
            digest.digest(password.toByteArray(Charsets.UTF_8))
        }
        return derived.toHex()
    }

    fun verifyPassword(password: String, saltHex: String, expectedHashHex: String): Boolean {
        val computed = hashPassword(password, saltHex).hexToBytes()
        val expected = expectedHashHex.hexToBytes()
        return MessageDigest.isEqual(computed, expected)
    }

    private fun ByteArray.toHex(): String =
        joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray {
        if (length % 2 != 0) return ByteArray(0)
        return ByteArray(length / 2) { idx ->
            substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
        }
    }
}
