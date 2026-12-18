package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.Agent
import com.example.data.model.AgentContribution
import com.example.data.model.BirthdayEvent
import com.example.data.model.WorkspaceSettings

@Entity(
    tableName = "local_accounts",
    indices = [Index(value = ["identifier"], unique = true)]
)
data class LocalAccountEntity(
    @PrimaryKey val userId: String,
    val identifier: String,
    val identifierType: String,
    val displayName: String,
    val birthDay: Int,
    val birthMonth: Int,
    val birthYear: Int,
    val passwordHash: String,
    val passwordSalt: String,
    val createdAtMillis: Long,
)

@Entity(tableName = "workspace_settings")
data class WorkspaceSettingsEntity(
    @PrimaryKey val userId: String,
    val organizerName: String,
    val organizerBirthDay: Long,
    val organizerBirthMonth: Long,
    val organizerBirthYear: Long,
    val companyName: String,
    val defaultContributionAmount: Double,
    val currency: String,
    val reminderDaysBefore: Long,
    val notificationsEnabled: Boolean,
    val reminderHour: Long,
    val updatedAtMillis: Long,
)

@Entity(
    tableName = "agents",
    indices = [Index(value = ["userId"])]
)
data class AgentEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val fullName: String,
    val department: String,
    val role: String,
    val birthDay: Long,
    val birthMonth: Long,
    val birthYear: Long?,
    val giftIdeas: String,
    val avatarColorIndex: Long,
    val active: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
)

@Entity(
    tableName = "birthday_events",
    indices = [Index(value = ["userId"])]
)
data class BirthdayEventEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val agentId: String,
    val agentName: String,
    val agentDepartment: String,
    val celebrationYear: Long,
    val birthDay: Long,
    val birthMonth: Long,
    val imposedAmountPerAgent: Double,
    val currency: String,
    val giftTitle: String,
    val partyDetails: String,
    val status: String,
    val paidCount: Long,
    val totalContributors: Long,
    val collectedAmount: Double,
    val targetAmount: Double,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
)

@Entity(
    tableName = "contributions",
    primaryKeys = ["eventId", "contributorAgentId"],
    indices = [Index(value = ["userId", "eventId"])]
)
data class AgentContributionEntity(
    val userId: String,
    val eventId: String,
    val contributorAgentId: String,
    val contributorName: String,
    val contributorDepartment: String,
    val amountImposed: Double,
    val paid: Boolean,
    val paymentMethod: String,
    val note: String,
    val paidAtMillis: Long?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
)

fun WorkspaceSettingsEntity.toDomain(): WorkspaceSettings = WorkspaceSettings(
    userId = userId,
    organizerName = organizerName,
    organizerBirthDay = organizerBirthDay,
    organizerBirthMonth = organizerBirthMonth,
    organizerBirthYear = organizerBirthYear,
    companyName = companyName,
    defaultContributionAmount = defaultContributionAmount,
    currency = currency,
    reminderDaysBefore = reminderDaysBefore,
    notificationsEnabled = notificationsEnabled,
    reminderHour = reminderHour,
    updatedAtMillis = updatedAtMillis
)

fun AgentEntity.toDomain(): Agent = Agent(
    id = id,
    userId = userId,
    fullName = fullName,
    department = department,
    role = role,
    birthDay = birthDay,
    birthMonth = birthMonth,
    birthYear = birthYear,
    giftIdeas = giftIdeas,
    avatarColorIndex = avatarColorIndex,
    active = active,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun BirthdayEventEntity.toDomain(): BirthdayEvent = BirthdayEvent(
    id = id,
    userId = userId,
    agentId = agentId,
    agentName = agentName,
    agentDepartment = agentDepartment,
    celebrationYear = celebrationYear,
    birthDay = birthDay,
    birthMonth = birthMonth,
    imposedAmountPerAgent = imposedAmountPerAgent,
    currency = currency,
    giftTitle = giftTitle,
    partyDetails = partyDetails,
    status = status,
    paidCount = paidCount,
    totalContributors = totalContributors,
    collectedAmount = collectedAmount,
    targetAmount = targetAmount,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun AgentContributionEntity.toDomain(): AgentContribution = AgentContribution(
    id = contributorAgentId,
    userId = userId,
    eventId = eventId,
    contributorAgentId = contributorAgentId,
    contributorName = contributorName,
    contributorDepartment = contributorDepartment,
    amountImposed = amountImposed,
    paid = paid,
    paymentMethod = paymentMethod,
    note = note,
    paidAtMillis = paidAtMillis,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)
