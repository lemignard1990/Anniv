package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.auth.AuthMethod
import com.example.auth.LocalAuthManager
import com.example.ui.components.BrandPosterHeader
import com.example.ui.components.EmptyCelebrationIllustration
import com.example.ui.components.NavyGoldWaveBanner
import com.example.ui.theme.CelebrationScriptStyle
import com.example.ui.theme.TileBlueTop
import com.example.ui.theme.TileGoldBottom
import com.example.ui.theme.TileVioletTop
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    authManager: LocalAuthManager,
    onAuthSuccess: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var isRegisterMode by remember { mutableStateOf(false) }
    var authMethod by remember { mutableStateOf(AuthMethod.PHONE) }

    var fullName by remember { mutableStateOf("") }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceContainerLow
                    )
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BrandPosterHeader(
                titlePrimary = "Anniv",
                titleGold = "Équipe",
                tagline = "Ne ratez plus aucun anniversaire !"
            )

            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        EmptyCelebrationIllustration(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                        )
                        Text(
                            text = "Célébrons les moments précieux de la vie !",
                            style = CelebrationScriptStyle.copy(fontSize = 18.sp),
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp, start = 12.dp, end = 12.dp)
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !isRegisterMode,
                    onClick = {
                        isRegisterMode = false
                        errorMessage = null
                    },
                    label = { Text("Se connecter") },
                    modifier = Modifier.testTag("mode_login_chip")
                )
                FilterChip(
                    selected = isRegisterMode,
                    onClick = {
                        isRegisterMode = true
                        errorMessage = null
                    },
                    label = { Text("Créer un compte") },
                    modifier = Modifier.testTag("mode_register_chip")
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (isRegisterMode) {
                        "Créer votre compte"
                    } else {
                        "Connexion à votre espace"
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (isRegisterMode) {
                        "Inscrivez-vous librement avec votre numéro de téléphone ou votre e-mail."
                    } else {
                        "Connectez-vous avec votre téléphone ou votre e-mail pour retrouver vos agents et cotisations."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AuthMethod.entries.forEach { method ->
                            FilterChip(
                                selected = authMethod == method,
                                onClick = {
                                    authMethod = method
                                    identifier = ""
                                    errorMessage = null
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (method == AuthMethod.PHONE) Icons.Filled.Phone else Icons.Filled.Email,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(method.labelFr) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auth_method_${method.code.lowercase()}")
                            )
                        }
                    }

                    if (isRegisterMode) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = {
                                fullName = it.take(80)
                                errorMessage = null
                            },
                            label = { Text("Nom complet *") },
                            placeholder = { Text("Ex. Claire Martin") },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_name_input")
                        )
                    }

                    OutlinedTextField(
                        value = identifier,
                        onValueChange = {
                            identifier = it.take(100)
                            errorMessage = null
                        },
                        label = {
                            Text(
                                if (authMethod == AuthMethod.PHONE) "Numéro de téléphone *"
                                else "Adresse e-mail *"
                            )
                        },
                        placeholder = {
                            Text(
                                if (authMethod == AuthMethod.PHONE) "+33 6 12 34 56 78"
                                else "claire@entreprise.fr"
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (authMethod == AuthMethod.PHONE) Icons.Filled.Phone else Icons.Filled.Email,
                                contentDescription = null
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (authMethod == AuthMethod.PHONE) KeyboardType.Phone else KeyboardType.Email
                        ),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_identifier_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it.take(64)
                            errorMessage = null
                        },
                        label = { Text("Mot de passe (6 caractères min.) *") },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (passwordVisible) "Masquer le mot de passe" else "Afficher le mot de passe"
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_password_input")
                    )

                    errorMessage?.let { msg ->
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            scope.launch {
                                val result = if (isRegisterMode) {
                                    authManager.registerAccount(
                                        method = authMethod,
                                        rawIdentifier = identifier,
                                        password = password,
                                        displayName = fullName
                                    )
                                } else {
                                    authManager.signIn(
                                        method = authMethod,
                                        rawIdentifier = identifier,
                                        password = password
                                    )
                                }
                                result.onSuccess {
                                    isLoading = false
                                    onAuthSuccess()
                                }.onFailure { err ->
                                    isLoading = false
                                    errorMessage = err.localizedMessage ?: "Une erreur est survenue."
                                }
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("auth_submit_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Icon(
                                imageVector = if (isRegisterMode) Icons.Filled.PersonAdd else Icons.AutoMirrored.Filled.Login,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isRegisterMode) "Créer mon compte" else "Se connecter")
                        }
                    }
                }
            }

            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AuthFeatureRow(
                        icon = Icons.Filled.NotificationsActive,
                        tintColor = TileVioletTop,
                        title = "Rappel automatique 1 semaine avant",
                        description = "Alerte J-7 et Jour J pour anticiper cadeaux et gâteaux."
                    )
                    AuthFeatureRow(
                        icon = Icons.Filled.Savings,
                        tintColor = TileGoldBottom,
                        title = "Cotisation imposée intégrée",
                        description = "Montant fixe appliqué automatiquement à tous les agents enregistrés."
                    )
                    AuthFeatureRow(
                        icon = Icons.Filled.Group,
                        tintColor = TileBlueTop,
                        title = "Stockage local hors ligne",
                        description = "Vos comptes, agents et cotisations restent enregistrés sur votre appareil."
                    )
                }
            }

            NavyGoldWaveBanner(
                message = "Profitez pleinement de la vie !",
                modifier = Modifier.clip(MaterialTheme.shapes.medium)
            )

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun AuthFeatureRow(
    icon: ImageVector,
    tintColor: androidx.compose.ui.graphics.Color,
    title: String,
    description: String,
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = tintColor.copy(alpha = 0.14f),
            shape = MaterialTheme.shapes.small
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tintColor,
                modifier = Modifier
                    .padding(8.dp)
                    .size(20.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
