package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Agent
import com.example.data.model.AgentContribution
import com.example.data.model.BirthdayConstants
import com.example.data.model.BirthdayDateUtils
import com.example.data.model.BirthdayEvent
import com.example.data.model.EventStatus
import com.example.data.model.WorkspaceSettings
import com.example.ui.components.AgentAvatar
import com.example.ui.components.CampaignSummaryCard
import com.example.ui.components.CountdownBadge
import com.example.ui.components.EventStatusBadge
import com.example.ui.theme.AgentAvatarColors
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.SuccessContainerDark
import com.example.ui.theme.SuccessContainerLight
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SuccessTextDark
import com.example.ui.viewmodel.UiState

private enum class CampaignFilter(val label: String) {
    ACTIVE("En cours"),
    READY("Prêts"),
    CELEBRATED("Clôturés"),
    ALL("Tous")
}

@Composable
fun ContributionsScreen(
    events: List<BirthdayEvent>,
    agents: List<Agent>,
    settings: WorkspaceSettings,
    onSelectEvent: (BirthdayEvent) -> Unit,
    onOpenCampaignForAgent: (Agent) -> Unit,
) {
    var selectedFilter by remember { mutableStateOf(CampaignFilter.ACTIVE) }

    val filteredEvents = remember(events, selectedFilter) {
        when (selectedFilter) {
            CampaignFilter.ACTIVE -> events.filter {
                it.eventStatus == EventStatus.COLLECTING || it.eventStatus == EventStatus.UPCOMING
            }
            CampaignFilter.READY -> events.filter { it.eventStatus == EventStatus.READY }
            CampaignFilter.CELEBRATED -> events.filter { it.eventStatus == EventStatus.CELEBRATED }
            CampaignFilter.ALL -> events
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CampaignFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) }
                    )
                }
            }

            if (filteredEvents.isEmpty()) {
                val activeAgents = agents.filter { it.active }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CardGiftcard,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(18.dp)
                                .size(36.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Aucune cotisation dans cet onglet",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Les campagnes s'ouvrent automatiquement ${settings.reminderDaysBefore} jours avant chaque anniversaire, ou manuellement sur un agent.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val nextAgent = activeAgents.minByOrNull {
                        BirthdayDateUtils.daysUntil(it.birthDay.toInt(), it.birthMonth.toInt())
                    }
                    if (nextAgent != null && selectedFilter == CampaignFilter.ACTIVE) {
                        Spacer(modifier = Modifier.height(16.dp))
                        FilledTonalButton(onClick = { onOpenCampaignForAgent(nextAgent) }) {
                            Text("Ouvrir pour ${nextAgent.fullName}")
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredEvents, key = { it.id }) { event ->
                        CampaignSummaryCard(
                            event = event,
                            onClick = { onSelectEvent(event) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampaignDetailScreen(
    event: BirthdayEvent,
    contributionsState: UiState<List<AgentContribution>>,
    allAgents: List<Agent>,
    settings: WorkspaceSettings,
    onBack: () -> Unit,
    onToggleContribution: (AgentContribution, Boolean, String, String, List<AgentContribution>) -> Unit,
    onMarkAllPaid: (List<AgentContribution>) -> Unit,
    onSyncAgents: () -> Unit,
    onUpdateEventDetails: (String, String, Double, List<AgentContribution>) -> Unit,
    onCloseCampaign: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showCloseConfirm by remember { mutableStateOf(false) }
    var editingContribution by remember { mutableStateOf<AgentContribution?>(null) }
    val isLocked = event.eventStatus == EventStatus.CELEBRATED

    val contributions = (contributionsState as? UiState.Success)?.data ?: emptyList()
    val days = BirthdayDateUtils.daysUntil(event.birthDay.toInt(), event.birthMonth.toInt())
    val formattedDate = BirthdayDateUtils.formatFrenchDate(event.birthDay.toInt(), event.birthMonth.toInt())

    val activeOtherAgentCount = allAgents.count { it.active && it.id != event.agentId }
    val hasMissingAgents = !isLocked && activeOtherAgentCount > contributions.size

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = event.agentName,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${event.agentDepartment} • $formattedDate",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("campaign_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Retour"
                    )
                }
            },
            actions = {
                IconButton(
                    onClick = {
                        val shareText = buildShareSummaryText(event, contributions)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Cotisation anniversaire ${event.agentName}")
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(intent, "Partager le récapitulatif"))
                    }
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Partager le récapitulatif"
                    )
                }
                if (!isLocked) {
                    IconButton(onClick = { showEditDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Modifier l'organisation"
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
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
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                EventStatusBadge(status = event.eventStatus)
                                CountdownBadge(daysUntil = days)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Text(
                                        text = "Montant collecté",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = BirthdayDateUtils.formatAmount(event.collectedAmount, event.currency),
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Objectif (${event.totalContributors} agents)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = BirthdayDateUtils.formatAmount(event.targetAmount, event.currency),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { event.progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(MaterialTheme.shapes.extraSmall),
                                color = if (event.eventStatus == EventStatus.READY || isLocked) {
                                    SuccessEmerald
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round
                            )

                            Text(
                                text = "Cotisation imposée : ${BirthdayDateUtils.formatAmount(event.imposedAmountPerAgent, event.currency)} par agent • ${event.paidCount}/${event.totalContributors} réglées",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CardGiftcard,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = event.giftTitle.ifBlank { "Cadeau commun à définir" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Event,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = event.partyDetails.ifBlank { "Lieu et horaire à confirmer" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (!isLocked) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (contributions.any { !it.paid }) {
                                FilledTonalButton(
                                    onClick = { onMarkAllPaid(contributions) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mark_all_paid_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DoneAll,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Tout encaisser", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (hasMissingAgents) {
                                OutlinedButton(
                                    onClick = onSyncAgents,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Sync,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sync agents", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Button(
                                onClick = { showCloseConfirm = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("close_campaign_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Celebration,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Clôturer", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Cotisations des agents (${contributions.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                when (contributionsState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    is UiState.Error -> {
                        item {
                            Text(
                                text = contributionsState.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (contributions.isEmpty()) {
                            item {
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Aucun autre agent actif à solliciter",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Ajoutez d'autres collaborateurs dans l'onglet Équipe puis appuyez sur Sync agents pour leur imposer la cotisation.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!isLocked && activeOtherAgentCount > 0) {
                                            FilledTonalButton(onClick = onSyncAgents) {
                                                Text("Synchroniser l'équipe")
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            items(contributions, key = { it.contributorAgentId }) { contrib ->
                                ContributorPaymentRow(
                                    contribution = contrib,
                                    currency = event.currency,
                                    isLocked = isLocked,
                                    onQuickToggle = {
                                        if (!isLocked) {
                                            val nextPaid = !contrib.paid
                                            onToggleContribution(
                                                contrib,
                                                nextPaid,
                                                if (nextPaid) contrib.paymentMethod.ifBlank { "Espèces" } else "",
                                                contrib.note,
                                                contributions
                                            )
                                        }
                                    },
                                    onEditPayment = {
                                        if (!isLocked) editingContribution = contrib
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        EditCampaignDetailsDialog(
            event = event,
            onDismiss = { showEditDialog = false },
            onConfirm = { gift, party, amount ->
                onUpdateEventDetails(gift, party, amount, contributions)
                showEditDialog = false
            }
        )
    }

    editingContribution?.let { target ->
        ContributionPaymentDialog(
            contribution = target,
            currency = event.currency,
            onDismiss = { editingContribution = null },
            onConfirm = { paid, method, note ->
                onToggleContribution(target, paid, method, note, contributions)
                editingContribution = null
            }
        )
    }

    if (showCloseConfirm) {
        AlertDialog(
            onDismissRequest = { showCloseConfirm = false },
            icon = { Icon(Icons.Filled.Cake, contentDescription = null) },
            title = { Text("Clôturer la fête de ${event.agentName} ?") },
            text = {
                Text("Une fois marquée comme « Fêté », la campagne est archivée et les cotisations ne pourront plus être modifiées.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCloseCampaign()
                        showCloseConfirm = false
                    }
                ) {
                    Text("Confirmer la clôture")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCloseConfirm = false }) {
                    Text("Annuler")
                }
            }
        )
    }
}

@Composable
private fun ContributorPaymentRow(
    contribution: AgentContribution,
    currency: String,
    isLocked: Boolean,
    onQuickToggle: () -> Unit,
    onEditPayment: () -> Unit,
) {
    val isDark = LocalAppDarkTheme.current
    val badgeBg = if (contribution.paid) {
        if (isDark) SuccessContainerDark else SuccessContainerLight
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val badgeFg = if (contribution.paid) {
        if (isDark) SuccessTextDark else SuccessEmerald
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        onClick = onEditPayment,
        enabled = !isLocked,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AgentAvatar(
                fullName = contribution.contributorName,
                colorIndex = (contribution.contributorName.hashCode().let { if (it < 0) -it else it }) % AgentAvatarColors.size,
                size = 40.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contribution.contributorName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(contribution.contributorDepartment)
                        if (contribution.paid && contribution.paymentMethod.isNotBlank()) {
                            append(" • ${contribution.paymentMethod}")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = badgeBg,
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = BirthdayDateUtils.formatAmount(contribution.amountImposed, currency),
                    style = MaterialTheme.typography.labelMedium,
                    color = badgeFg,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(
                onClick = onQuickToggle,
                enabled = !isLocked,
                modifier = Modifier.testTag("toggle_paid_${contribution.contributorAgentId}")
            ) {
                Icon(
                    imageVector = if (contribution.paid) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = if (contribution.paid) "Marquer non payé" else "Marquer payé",
                    tint = if (contribution.paid) SuccessEmerald else MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
private fun EditCampaignDetailsDialog(
    event: BirthdayEvent,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Double) -> Unit,
) {
    var giftTitle by remember(event) { mutableStateOf(event.giftTitle) }
    var partyDetails by remember(event) { mutableStateOf(event.partyDetails) }
    var amountText by remember(event) { mutableStateOf(event.imposedAmountPerAgent.toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Organisation & Cotisation") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        amountText = input.filter { it.isDigit() || it == '.' }
                    },
                    label = { Text("Montant imposé par agent (${event.currency})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = giftTitle,
                    onValueChange = { giftTitle = it.take(100) },
                    label = { Text("Cadeau prévu") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = partyDetails,
                    onValueChange = { partyDetails = it.take(200) },
                    label = { Text("Lieu, date et heure de la fête") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = amountText.toDoubleOrNull()
                    if (parsed == null || parsed < 0.0 || parsed > 1_000_000.0) {
                        errorMsg = "Montant invalide."
                    } else {
                        onConfirm(giftTitle.trim(), partyDetails.trim(), parsed)
                    }
                }
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}

@Composable
private fun ContributionPaymentDialog(
    contribution: AgentContribution,
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: (Boolean, String, String) -> Unit,
) {
    var paid by remember(contribution) { mutableStateOf(contribution.paid) }
    var method by remember(contribution) {
        mutableStateOf(contribution.paymentMethod.ifBlank { BirthdayConstants.PAYMENT_METHODS.first() })
    }
    var note by remember(contribution) { mutableStateOf(contribution.note) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(contribution.contributorName) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Cotisation imposée : ${BirthdayDateUtils.formatAmount(contribution.amountImposed, currency)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = paid,
                        onClick = { paid = true },
                        label = { Text("Payé") }
                    )
                    FilterChip(
                        selected = !paid,
                        onClick = { paid = false },
                        label = { Text("À payer") }
                    )
                }
                if (paid) {
                    Text(
                        text = "Mode de paiement",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BirthdayConstants.PAYMENT_METHODS.forEach { option ->
                            FilterChip(
                                selected = method == option,
                                onClick = { method = option },
                                label = { Text(option) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(150) },
                    label = { Text("Note (optionnel)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(paid, if (paid) method else "", note.trim())
                }
            ) {
                Text("Valider")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}

private fun buildShareSummaryText(
    event: BirthdayEvent,
    contributions: List<AgentContribution>,
): String {
    val date = BirthdayDateUtils.formatFrenchDate(event.birthDay.toInt(), event.birthMonth.toInt())
    val imposed = BirthdayDateUtils.formatAmount(event.imposedAmountPerAgent, event.currency)
    val collected = BirthdayDateUtils.formatAmount(event.collectedAmount, event.currency)
    val target = BirthdayDateUtils.formatAmount(event.targetAmount, event.currency)
    val paidNames = contributions.filter { it.paid }.joinToString(", ") { it.contributorName }
    val unpaidNames = contributions.filter { !it.paid }.joinToString(", ") { it.contributorName }

    return buildString {
        appendLine("🎂 Anniversaire de ${event.agentName} ($date)")
        appendLine("💰 Cotisation imposée : $imposed / agent")
        appendLine("📊 Collecté : $collected / $target (${event.paidCount}/${event.totalContributors} agents)")
        if (event.giftTitle.isNotBlank()) appendLine("🎁 Cadeau : ${event.giftTitle}")
        if (event.partyDetails.isNotBlank()) appendLine("📍 Organisation : ${event.partyDetails}")
        if (paidNames.isNotBlank()) appendLine("✅ Payé : $paidNames")
        if (unpaidNames.isNotBlank()) appendLine("⏳ En attente : $unpaidNames")
    }
}
