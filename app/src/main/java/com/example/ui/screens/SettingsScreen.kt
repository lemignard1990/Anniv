package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.LocalUserSession
import com.example.data.model.Agent
import com.example.data.model.BirthdayDateUtils
import com.example.data.model.BirthdayEvent
import com.example.data.model.EventStatus
import com.example.data.model.WorkspaceSettings
import com.example.ui.components.AgentAvatar
import com.example.ui.theme.AppThemeMode
import com.example.ui.viewmodel.DashboardOverview
import kotlinx.coroutines.launch

private enum class BulkConfirmAction {
    CLOSE_ALL_CAMPAIGNS,
    CLEAR_CAMPAIGNS,
    CLEAR_ALL_DATA,
}

@Composable
fun SettingsScreen(
    session: LocalUserSession,
    overview: DashboardOverview,
    themeMode: AppThemeMode,
    onSelectTheme: (AppThemeMode) -> Unit,
    onChangePassword: suspend (currentPassword: String, newPassword: String) -> Result<Unit>,
    onDeleteAccount: suspend (password: String) -> Result<Unit>,
    onSetAllAgentsActive: (Boolean) -> Unit,
    onCloseAllCampaigns: () -> Unit,
    onClearCampaigns: () -> Unit,
    onClearAllWorkspaceData: () -> Unit,
    onShowFeedback: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var pendingBulkAction by remember { mutableStateOf<BulkConfirmAction?>(null) }

    val activeAgentCount = remember(overview.agents) { overview.agents.count { it.active } }
    val activeEventCount = remember(overview.events) {
        overview.events.count { it.eventStatus != EventStatus.CELEBRATED }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Account, Password & Sign Out
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AgentAvatar(
                                fullName = overview.settings.organizerName.ifBlank { session.displayName },
                                colorIndex = 0,
                                size = 48.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = overview.settings.organizerName.ifBlank { session.displayName },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${session.identifierType.labelFr} : ${session.identifier}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = overview.settings.companyName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { showChangePasswordDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("change_password_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LockReset,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Mot de passe", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Déconnexion", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            // 2. Theme Management
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Apparence et thème",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Choisissez le mode d'affichage de l'application.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                val icon = when (mode) {
                                    AppThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                                    AppThemeMode.LIGHT -> Icons.Filled.LightMode
                                    AppThemeMode.DARK -> Icons.Filled.DarkMode
                                }
                                FilterChip(
                                    selected = themeMode == mode,
                                    onClick = { onSelectTheme(mode) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(mode.labelFr, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_mode_${mode.code.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // 3. Bulk Data Management
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Storage,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Gestion globale des données",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${overview.agents.size} agent(s) ($activeAgentCount actif(s)) • ${overview.events.size} campagne(s) ($activeEventCount en cours)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = {
                                val summary = buildWorkspaceExportText(
                                    settings = overview.settings,
                                    agents = overview.agents,
                                    events = overview.events
                                )
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Données AnnivÉquipe - ${overview.settings.companyName}")
                                    putExtra(Intent.EXTRA_TEXT, summary)
                                }
                                context.startActivity(Intent.createChooser(intent, "Exporter les données"))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("export_workspace_data_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Exporter le récapitulatif complet")
                        }

                        if (overview.agents.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onSetAllAgentsActive(true) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bulk_activate_agents_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Tout activer", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = { onSetAllAgentsActive(false) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bulk_deactivate_agents_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Group,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Tout désactiver", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        if (activeEventCount > 0) {
                            OutlinedButton(
                                onClick = { pendingBulkAction = BulkConfirmAction.CLOSE_ALL_CAMPAIGNS },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bulk_close_campaigns_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DoneAll,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Clôturer toutes les campagnes actives ($activeEventCount)")
                            }
                        }

                        if (overview.events.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { pendingBulkAction = BulkConfirmAction.CLEAR_CAMPAIGNS },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bulk_clear_campaigns_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Réinitialiser les cotisations et campagnes")
                            }
                        }

                        if (overview.agents.isNotEmpty() || overview.events.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { pendingBulkAction = BulkConfirmAction.CLEAR_ALL_DATA },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bulk_clear_all_data_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Effacer tous les agents et cotisations")
                            }
                        }
                    }
                }
            }

            // 4. Delete Account Danger Zone
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "Suppression du compte",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Text(
                            text = "Supprime définitivement votre compte organisateur, vos agents, vos campagnes et vos cotisations enregistrées sur cet appareil.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Button(
                            onClick = { showDeleteAccountDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delete_account_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Supprimer définitivement le compte")
                        }
                    }
                }
            }
        }
    }

    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            onDismiss = { showChangePasswordDialog = false },
            onSubmit = { currentPwd, newPwd, onResult ->
                scope.launch {
                    val res = onChangePassword(currentPwd, newPwd)
                    if (res.isSuccess) {
                        showChangePasswordDialog = false
                        onShowFeedback("Mot de passe mis à jour")
                    } else {
                        onResult(res.exceptionOrNull()?.localizedMessage ?: "Erreur lors de la modification.")
                    }
                }
            }
        )
    }

    if (showDeleteAccountDialog) {
        DeleteAccountConfirmDialog(
            identifier = session.identifier,
            onDismiss = { showDeleteAccountDialog = false },
            onConfirmDelete = { password, onError ->
                scope.launch {
                    val res = onDeleteAccount(password)
                    if (res.isSuccess) {
                        showDeleteAccountDialog = false
                    } else {
                        onError(res.exceptionOrNull()?.localizedMessage ?: "Impossible de supprimer le compte.")
                    }
                }
            }
        )
    }

    pendingBulkAction?.let { action ->
        val (title, body, confirmLabel) = when (action) {
            BulkConfirmAction.CLOSE_ALL_CAMPAIGNS -> Triple(
                "Clôturer les campagnes actives ?",
                "Toutes les collectes en cours ($activeEventCount) seront archivées en statut « Fêté ».",
                "Tout clôturer"
            )
            BulkConfirmAction.CLEAR_CAMPAIGNS -> Triple(
                "Réinitialiser les cotisations ?",
                "Toutes les campagnes et fiches de cotisation seront supprimées. Votre liste d'agents et vos paramètres seront conservés.",
                "Réinitialiser"
            )
            BulkConfirmAction.CLEAR_ALL_DATA -> Triple(
                "Effacer toutes les données d'équipe ?",
                "Tous les agents, campagnes et cotisations seront définitivement supprimés de l'application (votre compte reste actif).",
                "Tout effacer"
            )
        }
        AlertDialog(
            onDismissRequest = { pendingBulkAction = null },
            title = { Text(title) },
            text = { Text(body) },
            confirmButton = {
                Button(
                    onClick = {
                        when (action) {
                            BulkConfirmAction.CLOSE_ALL_CAMPAIGNS -> onCloseAllCampaigns()
                            BulkConfirmAction.CLEAR_CAMPAIGNS -> onClearCampaigns()
                            BulkConfirmAction.CLEAR_ALL_DATA -> onClearAllWorkspaceData()
                        }
                        pendingBulkAction = null
                    }
                ) {
                    Text(confirmLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingBulkAction = null }) {
                    Text("Annuler")
                }
            }
        )
    }
}

@Composable
private fun ChangePasswordDialog(
    onDismiss: () -> Unit,
    onSubmit: (currentPwd: String, newPwd: String, onError: (String) -> Unit) -> Unit,
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPasswords by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val visualTransform = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation()

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Changer le mot de passe") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = {
                        currentPassword = it.take(64)
                        errorMsg = null
                    },
                    label = { Text("Mot de passe actuel") },
                    visualTransformation = visualTransform,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { showPasswords = !showPasswords }) {
                            Icon(
                                imageVector = if (showPasswords) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showPasswords) "Masquer" else "Afficher"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("current_password_input")
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it.take(64)
                        errorMsg = null
                    },
                    label = { Text("Nouveau mot de passe (6 car. min.)") },
                    visualTransformation = visualTransform,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_password_input")
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it.take(64)
                        errorMsg = null
                    },
                    label = { Text("Confirmer le nouveau mot de passe") },
                    visualTransformation = visualTransform,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_password_input")
                )
                errorMsg?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    when {
                        currentPassword.isEmpty() -> errorMsg = "Saisissez le mot de passe actuel."
                        newPassword.length < 6 -> errorMsg = "Le nouveau mot de passe doit contenir au moins 6 caractères."
                        newPassword != confirmPassword -> errorMsg = "Les deux nouveaux mots de passe ne correspondent pas."
                        else -> {
                            isSubmitting = true
                            onSubmit(currentPassword, newPassword) { msg ->
                                isSubmitting = false
                                errorMsg = msg
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("confirm_change_password_button")
            ) {
                Text("Valider")
            }
        },
        dismissButton = {
            TextButton(enabled = !isSubmitting, onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}

@Composable
private fun DeleteAccountConfirmDialog(
    identifier: String,
    onDismiss: () -> Unit,
    onConfirmDelete: (password: String, onError: (String) -> Unit) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isDeleting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Filled.DeleteForever,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Supprimer le compte ?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Cette action est irréversible pour le compte $identifier. Confirmez avec votre mot de passe.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it.take(64)
                        errorMsg = null
                    },
                    label = { Text("Mot de passe") },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showPassword) "Masquer" else "Afficher"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_account_password_input")
                )
                errorMsg?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isDeleting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                onClick = {
                    if (password.isEmpty()) {
                        errorMsg = "Veuillez saisir votre mot de passe."
                    } else {
                        isDeleting = true
                        onConfirmDelete(password) { msg ->
                            isDeleting = false
                            errorMsg = msg
                        }
                    }
                },
                modifier = Modifier.testTag("confirm_delete_account_button")
            ) {
                Text("Supprimer")
            }
        },
        dismissButton = {
            TextButton(enabled = !isDeleting, onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}

private fun buildWorkspaceExportText(
    settings: WorkspaceSettings,
    agents: List<Agent>,
    events: List<BirthdayEvent>,
): String = buildString {
    appendLine("🎂 AnnivÉquipe — ${settings.companyName}")
    appendLine("Organisateur : ${settings.organizerName}")
    appendLine(
        "Cotisation imposée : ${BirthdayDateUtils.formatAmount(settings.defaultContributionAmount, settings.currency)} (J-${settings.reminderDaysBefore})"
    )
    appendLine()
    appendLine("👥 Agents enregistrés (${agents.size}) :")
    if (agents.isEmpty()) {
        appendLine("  Aucun agent enregistré.")
    } else {
        agents.forEach { agent ->
            val date = BirthdayDateUtils.formatFrenchDate(agent.birthDay.toInt(), agent.birthMonth.toInt())
            val status = if (agent.active) "Actif" else "Inactif"
            appendLine("  • ${agent.fullName} (${agent.department}) — $date [$status]")
        }
    }
    appendLine()
    appendLine("💰 Campagnes de cotisation (${events.size}) :")
    if (events.isEmpty()) {
        appendLine("  Aucune campagne enregistrée.")
    } else {
        events.forEach { event ->
            val collected = BirthdayDateUtils.formatAmount(event.collectedAmount, event.currency)
            val target = BirthdayDateUtils.formatAmount(event.targetAmount, event.currency)
            appendLine(
                "  • ${event.agentName} (${event.celebrationYear}) — ${event.eventStatus.labelFr} : $collected / $target (${event.paidCount}/${event.totalContributors})"
            )
        }
    }
}
