package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Agent
import com.example.data.model.BirthdayDateUtils
import com.example.data.model.BirthdayEvent
import com.example.data.model.EventStatus
import com.example.ui.components.AgentAvatar
import com.example.ui.components.BrandPosterHeader
import com.example.ui.components.CampaignSummaryCard
import com.example.ui.components.CountdownBadge
import com.example.ui.components.EmptyCelebrationIllustration
import com.example.ui.components.FestiveCelebrationHeroCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.NavyGoldWaveBanner
import com.example.ui.components.ReferenceQuickActionTilesRow
import com.example.ui.theme.CelebrationGold
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TileGoldBottom
import com.example.ui.viewmodel.DashboardOverview

@Composable
fun DashboardScreen(
    overview: DashboardOverview,
    onOpenCampaign: (BirthdayEvent) -> Unit,
    onStartCampaignForAgent: (Agent) -> Unit,
    onGoToAgents: () -> Unit,
    onGoToContributions: () -> Unit,
    onGoToReminders: () -> Unit,
    onGoToSettings: () -> Unit,
    onAddFirstAgent: () -> Unit,
) {
    val activeAgents = overview.agents.filter { it.active }
    val activeEvents = overview.events.filter { it.eventStatus != EventStatus.CELEBRATED }
    val totalCollected = activeEvents.sumOf { it.collectedAmount }
    val nextBirthdayAgent = activeAgents.minByOrNull {
        BirthdayDateUtils.daysUntil(it.birthDay.toInt(), it.birthMonth.toInt())
    }
    val nextBirthdayDays = nextBirthdayAgent?.let {
        BirthdayDateUtils.daysUntil(it.birthDay.toInt(), it.birthMonth.toInt())
    }

    val upcomingAgents = activeAgents
        .sortedBy { BirthdayDateUtils.daysUntil(it.birthDay.toInt(), it.birthMonth.toInt()) }
        .take(6)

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
            item {
                BrandPosterHeader(
                    titlePrimary = "Gestion ",
                    titleGold = "d'Anniversaire",
                    tagline = "Ne ratez plus aucun anniversaire !"
                )
            }

            item {
                FestiveCelebrationHeroCard(
                    companyName = overview.settings.companyName,
                    activeAgentCount = activeAgents.size,
                    imposedAmount = BirthdayDateUtils.formatAmount(
                        overview.settings.defaultContributionAmount,
                        overview.settings.currency
                    ),
                    reminderDays = overview.settings.reminderDaysBefore.toInt()
                )
            }

            item {
                ReferenceQuickActionTilesRow(
                    onOpenBirthdays = onGoToAgents,
                    onAddBirthday = onAddFirstAgent,
                    onOpenNotifications = onGoToReminders,
                    onOpenSettings = onGoToSettings
                )
            }

            if (overview.agents.isEmpty()) {
                item {
                    EmptyDashboardOnboardingCard(onAddFirstAgent = onAddFirstAgent)
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricCard(
                            title = "Caisse active",
                            value = BirthdayDateUtils.formatAmount(totalCollected, overview.settings.currency),
                            subtitle = "${activeEvents.size} collecte(s)",
                            icon = Icons.Filled.Savings,
                            accentColor = SuccessEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            title = "Prochain",
                            value = nextBirthdayDays?.let { BirthdayDateUtils.formatCountdownLabel(it) } ?: "—",
                            subtitle = nextBirthdayAgent?.fullName ?: "Aucun agent",
                            icon = Icons.Filled.Cake,
                            accentColor = TileGoldBottom,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (activeEvents.isNotEmpty()) {
                    item {
                        SectionHeaderRow(
                            title = "Cotisations en cours (J-${overview.settings.reminderDaysBefore})",
                            actionLabel = "Tout voir",
                            onAction = onGoToContributions
                        )
                    }
                    items(activeEvents.take(3), key = { it.id }) { event ->
                        CampaignSummaryCard(
                            event = event,
                            onClick = { onOpenCampaign(event) }
                        )
                    }
                }

                item {
                    SectionHeaderRow(
                        title = "Prochains anniversaires",
                        actionLabel = "Équipe (${overview.agents.size})",
                        onAction = onGoToAgents
                    )
                }

                items(upcomingAgents, key = { it.id }) { agent ->
                    val days = BirthdayDateUtils.daysUntil(agent.birthDay.toInt(), agent.birthMonth.toInt())
                    val year = BirthdayDateUtils.celebrationYear(agent.birthDay.toInt(), agent.birthMonth.toInt())
                    val existingEvent = overview.events.firstOrNull {
                        it.id == BirthdayDateUtils.deterministicEventId(agent.id, year)
                    }
                    UpcomingAgentBirthdayCard(
                        agent = agent,
                        daysUntil = days,
                        existingEvent = existingEvent,
                        reminderWindowDays = overview.settings.reminderDaysBefore.toInt(),
                        onOpenEvent = { ev -> onOpenCampaign(ev) },
                        onLaunchCampaign = { onStartCampaignForAgent(agent) }
                    )
                }

                item {
                    NavyGoldWaveBanner(
                        message = "Profitez pleinement de la vie !",
                        modifier = Modifier.clip(MaterialTheme.shapes.medium)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyDashboardOnboardingCard(onAddFirstAgent: () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EmptyCelebrationIllustration()
            Text(
                text = "Enregistrez vos premiers agents",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Ajoutez les collaborateurs de l'entreprise avec leur date de naissance. AnnivÉquipe déclenchera les rappels et imposera la cotisation une semaine avant chaque fête.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onAddFirstAgent,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CelebrationGold,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("empty_add_agent_button")
            ) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ajouter un agent")
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        TextButton(onClick = onAction) {
            Text(text = actionLabel)
        }
    }
}

@Composable
private fun UpcomingAgentBirthdayCard(
    agent: Agent,
    daysUntil: Int,
    existingEvent: BirthdayEvent?,
    reminderWindowDays: Int,
    onOpenEvent: (BirthdayEvent) -> Unit,
    onLaunchCampaign: () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AgentAvatar(
                fullName = agent.fullName,
                colorIndex = agent.avatarColorIndex.toInt()
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = agent.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${agent.department} • ${BirthdayDateUtils.formatFrenchDate(agent.birthDay.toInt(), agent.birthMonth.toInt())}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (daysUntil in 0..reminderWindowDays && existingEvent != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Text(
                            text = "Cotisation : ${existingEvent.paidCount}/${existingEvent.totalContributors} payés",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CountdownBadge(daysUntil = daysUntil)
                if (existingEvent != null) {
                    FilledTonalButton(
                        onClick = { onOpenEvent(existingEvent) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Payments,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Suivre", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    TextButton(
                        onClick = onLaunchCampaign,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Ouvrir cotisation", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
