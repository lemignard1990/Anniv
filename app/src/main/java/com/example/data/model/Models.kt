package com.example.data.model

import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

enum class EventStatus(val code: String, val labelFr: String) {
    UPCOMING("UPCOMING", "À venir"),
    COLLECTING("COLLECTING", "Cotisation en cours"),
    READY("READY", "Prêt pour la fête"),
    CELEBRATED("CELEBRATED", "Fêté");

    companion object {
        fun fromCode(raw: String?): EventStatus =
            entries.firstOrNull { it.code == raw } ?: COLLECTING
    }
}

data class WorkspaceSettings(
    val userId: String = "",
    val organizerName: String = "",
    val organizerBirthDay: Long = 1L,
    val organizerBirthMonth: Long = 1L,
    val organizerBirthYear: Long = 0L,
    val companyName: String = "Mon Entreprise",
    val defaultContributionAmount: Double = 10.0,
    val currency: String = "€",
    val reminderDaysBefore: Long = 7L,
    val notificationsEnabled: Boolean = true,
    val reminderHour: Long = 9L,
    val updatedAtMillis: Long = 0L,
)

data class SettingsSnapshot(
    val settings: WorkspaceSettings,
    val isConfigured: Boolean,
)

data class Agent(
    val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val department: String = "",
    val role: String = "",
    val birthDay: Long = 1L,
    val birthMonth: Long = 1L,
    val birthYear: Long? = null,
    val giftIdeas: String = "",
    val avatarColorIndex: Long = 0L,
    val active: Boolean = true,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
)

data class BirthdayEvent(
    val id: String = "",
    val userId: String = "",
    val agentId: String = "",
    val agentName: String = "",
    val agentDepartment: String = "",
    val celebrationYear: Long = 2026L,
    val birthDay: Long = 1L,
    val birthMonth: Long = 1L,
    val imposedAmountPerAgent: Double = 10.0,
    val currency: String = "€",
    val giftTitle: String = "",
    val partyDetails: String = "",
    val status: String = EventStatus.COLLECTING.code,
    val paidCount: Long = 0L,
    val totalContributors: Long = 0L,
    val collectedAmount: Double = 0.0,
    val targetAmount: Double = 0.0,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
) {
    val eventStatus: EventStatus
        get() = EventStatus.fromCode(status)

    val progressFraction: Float
        get() = if (targetAmount <= 0.0) {
            if (totalContributors > 0) (paidCount.toFloat() / totalContributors.toFloat()).coerceIn(0f, 1f) else 0f
        } else {
            (collectedAmount / targetAmount).toFloat().coerceIn(0f, 1f)
        }
}

data class AgentContribution(
    val id: String = "",
    val userId: String = "",
    val eventId: String = "",
    val contributorAgentId: String = "",
    val contributorName: String = "",
    val contributorDepartment: String = "",
    val amountImposed: Double = 10.0,
    val paid: Boolean = false,
    val paymentMethod: String = "",
    val note: String = "",
    val paidAtMillis: Long? = null,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
)

object BirthdayConstants {
    const val MIN_ACCOUNT_AGE = 25
    val SUPPORTED_CURRENCIES = listOf("€", "FCFA", "$", "CHF")
    val PAYMENT_METHODS = listOf("Espèces", "Virement", "Mobile Money", "Carte")
    val DEPARTMENT_SUGGESTIONS = listOf(
        "Informatique",
        "Ressources Humaines",
        "Commercial",
        "Finance",
        "Marketing",
        "Logistique",
        "Direction"
    )
    val FRENCH_MONTHS = listOf(
        "Janvier", "Février", "Mars", "Avril", "Mai", "Juin",
        "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre"
    )
}

object BirthdayDateUtils {

    private fun startOfDayCalendar(base: Calendar = Calendar.getInstance()): Calendar =
        (base.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

    private fun effectiveDayForYear(day: Int, month: Int, year: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return day.coerceIn(1, maxDay)
    }

    fun nextBirthdayInfo(
        birthDay: Int,
        birthMonth: Int,
        now: Calendar = Calendar.getInstance()
    ): Pair<Int, Int> {
        val today = startOfDayCalendar(now)
        val currentYear = today.get(Calendar.YEAR)

        fun dateForYear(year: Int): Calendar {
            val safeMonth = (birthMonth - 1).coerceIn(0, 11)
            val safeDay = effectiveDayForYear(birthDay, birthMonth, year)
            return Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, safeMonth)
                set(Calendar.DAY_OF_MONTH, safeDay)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        }

        var targetYear = currentYear
        var targetDate = dateForYear(targetYear)
        if (targetDate.before(today)) {
            targetYear += 1
            targetDate = dateForYear(targetYear)
        }

        val diffMillis = targetDate.timeInMillis - today.timeInMillis
        val daysUntil = ((diffMillis + 43_200_000L) / 86_400_000L).toInt().coerceAtLeast(0)
        return daysUntil to targetYear
    }

    fun daysUntil(birthDay: Int, birthMonth: Int): Int =
        nextBirthdayInfo(birthDay, birthMonth).first

    fun celebrationYear(birthDay: Int, birthMonth: Int): Int =
        nextBirthdayInfo(birthDay, birthMonth).second

    fun deterministicEventId(agentId: String, celebrationYear: Int): String =
        "${agentId}_${celebrationYear}"

    fun formatFrenchDate(day: Int, month: Int): String {
        val monthName = BirthdayConstants.FRENCH_MONTHS
            .getOrElse((month - 1).coerceIn(0, 11)) { "Janvier" }
            .lowercase(Locale.FRENCH)
        return "$day $monthName"
    }

    fun formatCountdownLabel(days: Int): String = when (days) {
        0 -> "Aujourd'hui !"
        1 -> "Demain"
        in 2..7 -> "J-$days"
        else -> "Dans $days j"
    }

    fun isValidCalendarDate(day: Int, month: Int, year: Int): Boolean {
        if (month !in 1..12 || year !in 1900..2100) return false
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return day in 1..maxDay
    }

    fun computeExactAge(
        birthDay: Int,
        birthMonth: Int,
        birthYear: Int,
        now: Calendar = Calendar.getInstance(),
    ): Int {
        val currentYear = now.get(Calendar.YEAR)
        val currentMonth = now.get(Calendar.MONTH) + 1
        val currentDay = now.get(Calendar.DAY_OF_MONTH)
        var age = currentYear - birthYear
        if (currentMonth < birthMonth || (currentMonth == birthMonth && currentDay < birthDay)) {
            age -= 1
        }
        return age
    }

    fun computeTurningAge(birthYear: Long?, celebrationYear: Int): Int? {
        val year = birthYear?.toInt() ?: return null
        val age = celebrationYear - year
        return if (age in 1..120) age else null
    }

    fun formatAmount(amount: Double, currency: String): String {
        val clean = if (currency == "FCFA") {
            NumberFormat.getIntegerInstance(Locale.FRANCE).format(amount.roundToLong())
        } else if (amount % 1.0 == 0.0) {
            NumberFormat.getIntegerInstance(Locale.FRANCE).format(amount.roundToLong())
        } else {
            String.format(Locale.FRANCE, "%.2f", amount)
        }
        return "$clean $currency"
    }

    fun initialsOf(fullName: String): String {
        val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.FRENCH)
            else -> "${parts.first().first().uppercaseChar()}${parts.last().first().uppercaseChar()}"
        }
    }
}
