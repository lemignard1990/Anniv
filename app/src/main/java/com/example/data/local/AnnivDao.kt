package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AnnivDao {

    // Local Accounts
    @Query("SELECT * FROM local_accounts WHERE identifier = :identifier LIMIT 1")
    suspend fun findAccountByIdentifier(identifier: String): LocalAccountEntity?

    @Query("SELECT * FROM local_accounts WHERE userId = :userId LIMIT 1")
    suspend fun findAccountById(userId: String): LocalAccountEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAccount(account: LocalAccountEntity)

    @Query("UPDATE local_accounts SET passwordHash = :passwordHash, passwordSalt = :passwordSalt WHERE userId = :userId")
    suspend fun updateAccountPassword(userId: String, passwordHash: String, passwordSalt: String)

    @Query("DELETE FROM local_accounts WHERE userId = :userId")
    suspend fun deleteAccountById(userId: String)

    // Settings
    @Query("SELECT * FROM workspace_settings WHERE userId = :userId LIMIT 1")
    fun observeSettings(userId: String): Flow<WorkspaceSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: WorkspaceSettingsEntity)

    @Query("DELETE FROM workspace_settings WHERE userId = :userId")
    suspend fun deleteSettingsForUser(userId: String)

    // Agents
    @Query("SELECT * FROM agents WHERE userId = :userId")
    fun observeAgents(userId: String): Flow<List<AgentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAgent(agent: AgentEntity)

    @Update
    suspend fun updateAgent(agent: AgentEntity)

    @Query("UPDATE agents SET active = :active, updatedAtMillis = :updatedAtMillis WHERE userId = :userId")
    suspend fun setAllAgentsActive(userId: String, active: Boolean, updatedAtMillis: Long)

    @Query("DELETE FROM agents WHERE id = :agentId AND userId = :userId")
    suspend fun deleteAgent(agentId: String, userId: String)

    @Query("DELETE FROM agents WHERE userId = :userId")
    suspend fun deleteAgentsForUser(userId: String)

    // Birthday Events
    @Query("SELECT * FROM birthday_events WHERE userId = :userId")
    fun observeBirthdayEvents(userId: String): Flow<List<BirthdayEventEntity>>

    @Query("SELECT * FROM birthday_events WHERE id = :eventId AND userId = :userId LIMIT 1")
    suspend fun getEventById(eventId: String, userId: String): BirthdayEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvent(event: BirthdayEventEntity)

    @Query("UPDATE birthday_events SET status = :status, updatedAtMillis = :updatedAt WHERE id = :eventId AND userId = :userId")
    suspend fun updateEventStatus(eventId: String, userId: String, status: String, updatedAt: Long)

    @Query("UPDATE birthday_events SET status = :closedStatus, updatedAtMillis = :updatedAt WHERE userId = :userId AND status != :closedStatus")
    suspend fun closeAllActiveEventsForUser(userId: String, closedStatus: String, updatedAt: Long)

    @Query("DELETE FROM birthday_events WHERE userId = :userId")
    suspend fun deleteEventsForUser(userId: String)

    // Contributions
    @Query("SELECT * FROM contributions WHERE userId = :userId AND eventId = :eventId")
    fun observeContributions(userId: String, eventId: String): Flow<List<AgentContributionEntity>>

    @Query("SELECT * FROM contributions WHERE userId = :userId AND eventId = :eventId")
    suspend fun getContributionsForEvent(userId: String, eventId: String): List<AgentContributionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContributions(contributions: List<AgentContributionEntity>)

    @Query("DELETE FROM contributions WHERE userId = :userId")
    suspend fun deleteContributionsForUser(userId: String)

    @Query(
        """
        UPDATE contributions
        SET paid = :paid, paymentMethod = :paymentMethod, note = :note, paidAtMillis = :paidAtMillis, updatedAtMillis = :updatedAtMillis
        WHERE userId = :userId AND eventId = :eventId AND contributorAgentId = :contributorAgentId
        """
    )
    suspend fun updateContributionPayment(
        userId: String,
        eventId: String,
        contributorAgentId: String,
        paid: Boolean,
        paymentMethod: String,
        note: String,
        paidAtMillis: Long?,
        updatedAtMillis: Long,
    )

    @Query(
        """
        UPDATE contributions
        SET paid = 1, paymentMethod = :paymentMethod, paidAtMillis = :paidAtMillis, updatedAtMillis = :updatedAtMillis
        WHERE userId = :userId AND eventId = :eventId AND paid = 0
        """
    )
    suspend fun markUnpaidContributionsPaid(
        userId: String,
        eventId: String,
        paymentMethod: String,
        paidAtMillis: Long,
        updatedAtMillis: Long,
    )

    @Query(
        """
        UPDATE contributions
        SET amountImposed = :amountImposed, updatedAtMillis = :updatedAtMillis
        WHERE userId = :userId AND eventId = :eventId
        """
    )
    suspend fun updateContributionAmountForEvent(
        userId: String,
        eventId: String,
        amountImposed: Double,
        updatedAtMillis: Long,
    )

    @Transaction
    suspend fun createEventWithContributions(
        event: BirthdayEventEntity,
        contributions: List<AgentContributionEntity>,
    ) {
        upsertEvent(event)
        if (contributions.isNotEmpty()) {
            insertContributions(contributions)
        }
    }

    @Transaction
    suspend fun addMissingContributionsAndUpdateEvent(
        newContributions: List<AgentContributionEntity>,
        updatedEvent: BirthdayEventEntity,
    ) {
        if (newContributions.isNotEmpty()) {
            insertContributions(newContributions)
        }
        upsertEvent(updatedEvent)
    }

    @Transaction
    suspend fun clearCampaignsAndContributions(userId: String) {
        deleteContributionsForUser(userId)
        deleteEventsForUser(userId)
    }

    @Transaction
    suspend fun clearAllWorkspaceData(userId: String) {
        deleteContributionsForUser(userId)
        deleteEventsForUser(userId)
        deleteAgentsForUser(userId)
    }

    @Transaction
    suspend fun deleteAllUserWorkspaceAndAccount(userId: String) {
        deleteContributionsForUser(userId)
        deleteEventsForUser(userId)
        deleteAgentsForUser(userId)
        deleteSettingsForUser(userId)
        deleteAccountById(userId)
    }
}
