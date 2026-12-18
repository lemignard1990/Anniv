package com.example.data.local

import com.example.data.model.Agent
import com.example.data.model.AgentContribution
import com.example.data.model.BirthdayConstants
import com.example.data.model.BirthdayDateUtils
import com.example.data.model.BirthdayEvent
import com.example.data.model.EventStatus
import com.example.data.model.SettingsSnapshot
import com.example.data.model.WorkspaceSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import kotlin.math.roundToInt

class BirthdayRepository(
    private val dao: AnnivDao,
    private val userId: String,
) {
    fun observeSettings(uid: String = userId): Flow<SettingsSnapshot> =
        dao.observeSettings(uid).map { entity ->
            if (entity == null) {
                SettingsSnapshot(
                    settings = WorkspaceSettings(userId = uid),
                    isConfigured = false
                )
            } else {
                SettingsSnapshot(
                    settings = entity.toDomain(),
                    isConfigured = true
                )
            }
        }

    fun observeAgents(uid: String = userId): Flow<List<Agent>> =
        dao.observeAgents(uid).map { entities ->
            entities.map { it.toDomain() }
                .sortedBy { BirthdayDateUtils.daysUntil(it.birthDay.toInt(), it.birthMonth.toInt()) }
        }

    fun observeBirthdayEvents(uid: String = userId): Flow<List<BirthdayEvent>> =
        dao.observeBirthdayEvents(uid).map { entities ->
            entities.map { it.toDomain() }.sortedWith(
                compareBy<BirthdayEvent> { it.eventStatus == EventStatus.CELEBRATED }
                    .thenBy { BirthdayDateUtils.daysUntil(it.birthDay.toInt(), it.birthMonth.toInt()) }
            )
        }

    fun observeContributions(uid: String = userId, eventId: String): Flow<List<AgentContribution>> =
        dao.observeContributions(uid, eventId).map { entities ->
            entities.map { it.toDomain() }.sortedWith(
                compareBy<AgentContribution> { it.paid }.thenBy { it.contributorName.lowercase() }
            )
        }

    suspend fun saveSettings(settings: WorkspaceSettings): Result<Unit> = runCatchingSuspend {
        val now = System.currentTimeMillis()
        dao.upsertSettings(
            WorkspaceSettingsEntity(
                userId = userId,
                organizerName = settings.organizerName.trim().take(80).ifBlank { "Organisateur" },
                organizerBirthDay = settings.organizerBirthDay,
                organizerBirthMonth = settings.organizerBirthMonth,
                organizerBirthYear = settings.organizerBirthYear,
                companyName = settings.companyName.trim().take(80).ifBlank { "Mon Entreprise" },
                defaultContributionAmount = settings.defaultContributionAmount.coerceIn(0.0, 1_000_000.0),
                currency = if (settings.currency in BirthdayConstants.SUPPORTED_CURRENCIES) settings.currency else "€",
                reminderDaysBefore = settings.reminderDaysBefore.coerceIn(1L, 30L),
                notificationsEnabled = settings.notificationsEnabled,
                reminderHour = settings.reminderHour.coerceIn(0L, 23L),
                updatedAtMillis = now
            )
        )
    }

    suspend fun addAgent(agent: Agent): Result<Unit> = runCatchingSuspend {
        val name = agent.fullName.trim().take(80)
        val dept = agent.department.trim().take(60)
        require(name.length >= 2) { "Le nom doit contenir au moins 2 caractères." }
        require(dept.isNotEmpty()) { "Le département est requis." }

        val now = System.currentTimeMillis()
        dao.insertAgent(
            AgentEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                fullName = name,
                department = dept,
                role = agent.role.trim().take(60),
                birthDay = agent.birthDay.coerceIn(1L, 31L),
                birthMonth = agent.birthMonth.coerceIn(1L, 12L),
                birthYear = agent.birthYear?.coerceIn(1920L, 2020L),
                giftIdeas = agent.giftIdeas.trim().take(200),
                avatarColorIndex = agent.avatarColorIndex.coerceIn(0L, 7L),
                active = agent.active,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }

    suspend fun updateAgent(agent: Agent): Result<Unit> = runCatchingSuspend {
        require(agent.id.isNotBlank()) { "Identifiant d'agent manquant." }
        val name = agent.fullName.trim().take(80)
        val dept = agent.department.trim().take(60)
        require(name.length >= 2) { "Le nom doit contenir au moins 2 caractères." }
        require(dept.isNotEmpty()) { "Le département est requis." }

        val now = System.currentTimeMillis()
        dao.updateAgent(
            AgentEntity(
                id = agent.id,
                userId = userId,
                fullName = name,
                department = dept,
                role = agent.role.trim().take(60),
                birthDay = agent.birthDay.coerceIn(1L, 31L),
                birthMonth = agent.birthMonth.coerceIn(1L, 12L),
                birthYear = agent.birthYear?.coerceIn(1920L, 2020L),
                giftIdeas = agent.giftIdeas.trim().take(200),
                avatarColorIndex = agent.avatarColorIndex.coerceIn(0L, 7L),
                active = agent.active,
                createdAtMillis = agent.createdAtMillis.takeIf { it > 0L } ?: now,
                updatedAtMillis = now
            )
        )
    }

    suspend fun deleteAgent(agentId: String): Result<Unit> = runCatchingSuspend {
        require(agentId.isNotBlank()) { "Identifiant d'agent manquant." }
        dao.deleteAgent(agentId, userId)
    }

    suspend fun openOrSyncCampaign(
        celebratedAgent: Agent,
        allAgents: List<Agent>,
        celebrationYear: Int,
        imposedAmount: Double,
        currency: String,
        giftTitle: String = celebratedAgent.giftIdeas.ifBlank { "Cadeau commun & carte d'équipe" },
        partyDetails: String = "À organiser en salle de pause",
    ): Result<String> = runCatchingSuspend {
        require(celebratedAgent.id.isNotBlank()) { "Agent invalide." }
        val eventId = BirthdayDateUtils.deterministicEventId(celebratedAgent.id, celebrationYear)
        val safeAmount = imposedAmount.coerceIn(0.0, 1_000_000.0)
        val safeCurrency = if (currency in BirthdayConstants.SUPPORTED_CURRENCIES) currency else "€"
        val contributors = allAgents.filter { it.active && it.id != celebratedAgent.id && it.id.isNotBlank() }
        val now = System.currentTimeMillis()

        val existingEvent = dao.getEventById(eventId, userId)
        if (existingEvent == null) {
            val totalCount = contributors.size.toLong()
            val target = totalCount * safeAmount
            val newEvent = BirthdayEventEntity(
                id = eventId,
                userId = userId,
                agentId = celebratedAgent.id,
                agentName = celebratedAgent.fullName.trim().take(80),
                agentDepartment = celebratedAgent.department.trim().take(60),
                celebrationYear = celebrationYear.toLong(),
                birthDay = celebratedAgent.birthDay.coerceIn(1L, 31L),
                birthMonth = celebratedAgent.birthMonth.coerceIn(1L, 12L),
                imposedAmountPerAgent = safeAmount,
                currency = safeCurrency,
                giftTitle = giftTitle.trim().take(100),
                partyDetails = partyDetails.trim().take(200),
                status = EventStatus.COLLECTING.code,
                paidCount = 0L,
                totalContributors = totalCount,
                collectedAmount = 0.0,
                targetAmount = target,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            val contribEntities = contributors.map { contributor ->
                AgentContributionEntity(
                    userId = userId,
                    eventId = eventId,
                    contributorAgentId = contributor.id,
                    contributorName = contributor.fullName.trim().take(80),
                    contributorDepartment = contributor.department.trim().take(60),
                    amountImposed = safeAmount,
                    paid = false,
                    paymentMethod = "",
                    note = "",
                    paidAtMillis = null,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            }
            dao.createEventWithContributions(newEvent, contribEntities)
        } else if (EventStatus.fromCode(existingEvent.status) != EventStatus.CELEBRATED) {
            val existingContribs = dao.getContributionsForEvent(userId, eventId)
            val existingIds = existingContribs.map { it.contributorAgentId }.toSet()
            val missing = contributors.filter { it.id !in existingIds }
            if (missing.isNotEmpty()) {
                val eventAmount = existingEvent.imposedAmountPerAgent
                val newContribs = missing.map { contributor ->
                    AgentContributionEntity(
                        userId = userId,
                        eventId = eventId,
                        contributorAgentId = contributor.id,
                        contributorName = contributor.fullName.trim().take(80),
                        contributorDepartment = contributor.department.trim().take(60),
                        amountImposed = eventAmount,
                        paid = false,
                        paymentMethod = "",
                        note = "",
                        paidAtMillis = null,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                }
                val newTotal = existingIds.size + missing.size
                val newTarget = newTotal * eventAmount
                val nextStatus = if (existingEvent.paidCount >= newTotal && newTotal > 0) {
                    EventStatus.READY.code
                } else {
                    EventStatus.COLLECTING.code
                }
                dao.addMissingContributionsAndUpdateEvent(
                    newContributions = newContribs,
                    updatedEvent = existingEvent.copy(
                        totalContributors = newTotal.toLong(),
                        targetAmount = newTarget,
                        status = nextStatus,
                        updatedAtMillis = now
                    )
                )
            }
        }
        eventId
    }

    suspend fun toggleContributionPaid(
        event: BirthdayEvent,
        contribution: AgentContribution,
        paid: Boolean,
        paymentMethod: String,
        note: String,
        allContributions: List<AgentContribution>,
    ): Result<Unit> = runCatchingSuspend {
        require(event.eventStatus != EventStatus.CELEBRATED) {
            "Cette campagne est clôturée."
        }
        val safeMethod = if (!paid) "" else {
            if (paymentMethod in BirthdayConstants.PAYMENT_METHODS) paymentMethod else "Espèces"
        }
        val now = System.currentTimeMillis()
        dao.updateContributionPayment(
            userId = userId,
            eventId = event.id,
            contributorAgentId = contribution.contributorAgentId,
            paid = paid,
            paymentMethod = safeMethod,
            note = note.trim().take(150),
            paidAtMillis = if (paid) now else null,
            updatedAtMillis = now
        )

        val updatedList = allContributions.map { item ->
            if (item.contributorAgentId == contribution.contributorAgentId) {
                item.copy(paid = paid, paymentMethod = safeMethod, note = note)
            } else item
        }
        val newPaidCount = updatedList.count { it.paid }.toLong()
        val totalCount = updatedList.size.toLong()
        val newCollected = updatedList.filter { it.paid }.sumOf { it.amountImposed }
        val newTarget = updatedList.sumOf { it.amountImposed }
        val nextStatus = if (totalCount > 0 && newPaidCount >= totalCount) {
            EventStatus.READY.code
        } else {
            EventStatus.COLLECTING.code
        }

        val currentEntity = dao.getEventById(event.id, userId)
        if (currentEntity != null) {
            dao.upsertEvent(
                currentEntity.copy(
                    paidCount = newPaidCount,
                    totalContributors = totalCount,
                    collectedAmount = newCollected,
                    targetAmount = newTarget,
                    status = nextStatus,
                    updatedAtMillis = now
                )
            )
        }
    }

    suspend fun markAllContributionsPaid(
        event: BirthdayEvent,
        allContributions: List<AgentContribution>,
        paymentMethod: String = "Espèces",
    ): Result<Unit> = runCatchingSuspend {
        require(event.eventStatus != EventStatus.CELEBRATED) { "Campagne déjà clôturée." }
        val safeMethod = if (paymentMethod in BirthdayConstants.PAYMENT_METHODS) paymentMethod else "Espèces"
        val now = System.currentTimeMillis()

        dao.markUnpaidContributionsPaid(
            userId = userId,
            eventId = event.id,
            paymentMethod = safeMethod,
            paidAtMillis = now,
            updatedAtMillis = now
        )
        val totalTarget = allContributions.sumOf { it.amountImposed }
        val currentEntity = dao.getEventById(event.id, userId)
        if (currentEntity != null) {
            dao.upsertEvent(
                currentEntity.copy(
                    paidCount = allContributions.size.toLong(),
                    totalContributors = allContributions.size.toLong(),
                    collectedAmount = totalTarget,
                    targetAmount = totalTarget,
                    status = EventStatus.READY.code,
                    updatedAtMillis = now
                )
            )
        }
    }

    suspend fun updateEventDetails(
        event: BirthdayEvent,
        giftTitle: String,
        partyDetails: String,
        imposedAmountPerAgent: Double,
        contributions: List<AgentContribution>,
    ): Result<Unit> = runCatchingSuspend {
        require(event.eventStatus != EventStatus.CELEBRATED) { "Campagne clôturée." }
        val safeAmount = imposedAmountPerAgent.coerceIn(0.0, 1_000_000.0)
        val now = System.currentTimeMillis()
        val amountChanged = (safeAmount * 100.0).roundToInt() != (event.imposedAmountPerAgent * 100.0).roundToInt()
        if (amountChanged) {
            dao.updateContributionAmountForEvent(userId, event.id, safeAmount, now)
        }
        val paidCount = contributions.count { it.paid }.toLong()
        val totalCount = contributions.size.toLong()
        val collected = if (amountChanged) paidCount * safeAmount else contributions.filter { it.paid }.sumOf { it.amountImposed }
        val target = if (amountChanged) totalCount * safeAmount else contributions.sumOf { it.amountImposed }

        val currentEntity = dao.getEventById(event.id, userId)
        if (currentEntity != null) {
            dao.upsertEvent(
                currentEntity.copy(
                    giftTitle = giftTitle.trim().take(100),
                    partyDetails = partyDetails.trim().take(200),
                    imposedAmountPerAgent = safeAmount,
                    collectedAmount = collected,
                    targetAmount = target,
                    updatedAtMillis = now
                )
            )
        }
    }

    suspend fun updateEventStatus(eventId: String, newStatus: EventStatus): Result<Unit> = runCatchingSuspend {
        require(eventId.isNotBlank())
        dao.updateEventStatus(eventId, userId, newStatus.code, System.currentTimeMillis())
    }

    suspend fun setAllAgentsActive(active: Boolean): Result<Unit> = runCatchingSuspend {
        dao.setAllAgentsActive(userId, active, System.currentTimeMillis())
    }

    suspend fun closeAllActiveCampaigns(): Result<Unit> = runCatchingSuspend {
        dao.closeAllActiveEventsForUser(userId, EventStatus.CELEBRATED.code, System.currentTimeMillis())
    }

    suspend fun clearCampaignsAndContributions(): Result<Unit> = runCatchingSuspend {
        dao.clearCampaignsAndContributions(userId)
    }

    suspend fun clearAllWorkspaceData(): Result<Unit> = runCatchingSuspend {
        dao.clearAllWorkspaceData(userId)
    }

    private inline fun <T> runCatchingSuspend(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
