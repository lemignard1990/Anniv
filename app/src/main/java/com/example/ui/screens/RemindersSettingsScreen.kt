package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Agent
import com.example.data.model.BirthdayConstants
import com.example.data.model.BirthdayDateUtils
import com.example.data.model.WorkspaceSettings
import com.example.notifications.BirthdayNotificationHelper
import com.example.ui.components.AgentAvatar
import com.example.ui.components.CountdownBadge
import com.example.ui.theme.SuccessEmerald

@Composable
fun RemindersSettingsScreen(
    settings: WorkspaceSettings,
    agents: List<Agent>,
    onSaveSettings: (WorkspaceSettings) -> Unit,
    onTestNotificationFeedback: (String) -> Unit,
) {
    val context = LocalContext.current
    var permissionGranted by remember {
        mutableStateOf(BirthdayNotificationHelper.hasNotificationPermission(context))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        if (granted) {
            onTestNotificationFeedback("Notifications système activées !")
        } else {
            onTestNotificationFeedback("Autorisation de notification refusée.")
        }
    }

    var organizerName by remember(settings.organizerName) { mutableStateOf(settings.organizerName) }
    var companyName by remember(settings.companyName) { mutableStateOf(settings.companyName) }
    var amountText by remember(settings.defaultContributionAmount) {
        mutableStateOf(
            if (settings.defaultContributionAmount % 1.0 == 0.0) {
                settings.defaultContributionAmount.toInt().toString()
            } else {
                settings.defaultContributionAmount.toString()
            }
        )
    }
    var currency by remember(settings.currency) { mutableStateOf(settings.currency) }
    var reminderDays by remember(settings.reminderDaysBefore) {
        mutableIntStateOf(settings.reminderDaysBefore.toInt().coerceIn(1, 30))
    }
    var notificationsEnabled by remember(settings.notificationsEnabled) {
        mutableStateOf(settings.notificationsEnabled)
    }

    val upcoming30Days = remember(agents) {
        agents.filter { it.active }
            .map { it to BirthdayDateUtils.daysUntil(it.birthDay.toInt(), it.birthMonth.toInt()) }
            .filter { it.second <= 30 }
            .sortedBy { it.second }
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
            // 1. System Notification Status & Test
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
                                color = if (permissionGranted) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.errorContainer
                                },
                                shape = MaterialTheme.shapes.small
                            ) {
                                Icon(
                                    imageVector = if (permissionGranted) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                                    contentDescription = null,
                                    tint = if (permissionGranted) SuccessEmerald else MaterialTheme.colorScheme.error,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (permissionGranted) "Notifications autorisées" else "Notifications désactivées",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Alertes automatiques à J-$reminderDays (ouverture cotisation) et le Jour J.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!permissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("grant_notifications_button")
                                ) {
                                    Text("Autoriser")
                                }
                            }
                            FilledTonalButton(
                                onClick = {
                                    if (!permissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        val amountVal = amountText.toDoubleOrNull() ?: settings.defaultContributionAmount
                                        val sent = BirthdayNotificationHelper.showTestNotification(
                                            context = context,
                                            companyName = companyName.ifBlank { settings.companyName },
                                            imposedAmount = amountVal,
                                            currency = currency
                                        )
                                        onTestNotificationFeedback(
                                            if (sent) "Notification test envoyée !" else "Veuillez autoriser les notifications dans les réglages."
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("test_notification_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tester une alerte J-$reminderDays")
                            }
                        }
                    }
                }
            }

            // 2. Contribution & Reminder Settings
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
                        Text(
                            text = "Règles de cotisation & rappels",
                            style = MaterialTheme.typography.titleMedium
                        )

                        OutlinedTextField(
                            value = organizerName,
                            onValueChange = { organizerName = it.take(80) },
                            label = { Text("Nom de l'organisateur") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = companyName,
                            onValueChange = { companyName = it.take(80) },
                            label = { Text("Nom de l'entreprise") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { input ->
                                amountText = input.filter { it.isDigit() || it == '.' }
                            },
                            label = { Text("Cotisation imposée par agent") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("default_amount_input")
                        )

                        Text(
                            text = "Devise",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BirthdayConstants.SUPPORTED_CURRENCIES.forEach { curr ->
                                FilterChip(
                                    selected = currency == curr,
                                    onClick = { currency = curr },
                                    label = { Text(curr) }
                                )
                            }
                        }

                        Text(
                            text = "Déclenchement cotisation & rappel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(3 to "3 j avant", 7 to "7 j (1 semaine)", 14 to "14 j avant").forEach { (daysVal, label) ->
                                FilterChip(
                                    selected = reminderDays == daysVal,
                                    onClick = { reminderDays = daysVal },
                                    label = { Text(label) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Rappels automatiques", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Vérification quotidienne en arrière-plan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = notificationsEnabled,
                                onCheckedChange = { notificationsEnabled = it }
                            )
                        }

                        Button(
                            onClick = {
                                val parsedAmount = amountText.toDoubleOrNull()?.coerceIn(0.0, 1_000_000.0)
                                    ?: settings.defaultContributionAmount
                                onSaveSettings(
                                    settings.copy(
                                        organizerName = organizerName.trim().ifBlank { "Organisateur" },
                                        companyName = companyName.trim().ifBlank { "Mon Entreprise" },
                                        defaultContributionAmount = parsedAmount,
                                        currency = currency,
                                        reminderDaysBefore = reminderDays.toLong(),
                                        notificationsEnabled = notificationsEnabled
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_settings_button")
                        ) {
                            Icon(imageVector = Icons.Filled.Save, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Enregistrer la configuration")
                        }
                    }
                }
            }

            // 3. 30-Day Reminder Calendar Preview
            item {
                Text(
                    text = "Rappels programmés (30 prochains jours)",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (upcoming30Days.isEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Text(
                            text = "Aucun anniversaire d'agent prévu dans les 30 prochains jours.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(upcoming30Days, key = { it.first.id }) { (agent, days) ->
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AgentAvatar(
                                fullName = agent.fullName,
                                colorIndex = agent.avatarColorIndex.toInt(),
                                size = 40.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(agent.fullName, style = MaterialTheme.typography.titleSmall)
                                val alertHint = when {
                                    days == 0 -> "Jour J • Fête aujourd'hui"
                                    days <= reminderDays -> "Cotisation J-$days active (${BirthdayDateUtils.formatAmount(settings.defaultContributionAmount, settings.currency)}/agent)"
                                    else -> "Rappel J-$reminderDays dans ${days - reminderDays} j"
                                }
                                Text(
                                    text = alertHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            CountdownBadge(daysUntil = days)
                        }
                    }
                }
            }
        }
    }
}
