package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.auth.AuthMethod
import com.example.auth.LocalAuthManager
import com.example.data.local.AnnivDatabase
import com.example.data.local.BirthdayRepository
import com.example.data.model.Agent
import com.example.data.model.WorkspaceSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalAuthAndRoomTest {

    private lateinit var context: Context
    private lateinit var db: AnnivDatabase
    private lateinit var authManager: LocalAuthManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("annivequipe_local_session", Context.MODE_PRIVATE).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(context, AnnivDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        authManager = LocalAuthManager(context, db.annivDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `register with phone works without age restriction and persists session`() = runBlocking {
        val eligible = authManager.registerAccount(
            method = AuthMethod.PHONE,
            rawIdentifier = "+33 6 12 34 56 78",
            password = "secret123",
            displayName = "Claire Martin"
        )
        assertTrue(eligible.isSuccess)
        val session = authManager.session.value
        assertNotNull(session)
        assertEquals("+33612345678", session?.identifier)

        authManager.signOut()
        assertNull(authManager.session.value)

        val loginResult = authManager.signIn(
            method = AuthMethod.PHONE,
            rawIdentifier = "+33 6 12 34 56 78",
            password = "secret123"
        )
        assertTrue(loginResult.isSuccess)
        assertEquals(session?.userId, authManager.session.value?.userId)
    }

    @Test
    fun `register with email and manage agents and J-7 contributions locally`() = runBlocking {
        val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)

        val reg = authManager.registerAccount(
            method = AuthMethod.EMAIL,
            rawIdentifier = "Claire.Martin@Entreprise.fr",
            password = "password99",
            displayName = "Claire Martin",
            birthDay = 10,
            birthMonth = 5,
            birthYear = currentYear - 35
        )
        assertTrue(reg.isSuccess)
        val userId = reg.getOrThrow().userId
        val repo = BirthdayRepository(db.annivDao(), userId)

        val settingsRes = repo.saveSettings(
            WorkspaceSettings(
                userId = userId,
                organizerName = "Claire Martin",
                organizerBirthDay = 10,
                organizerBirthMonth = 5,
                organizerBirthYear = (currentYear - 35).toLong(),
                companyName = "Atelier Horizon",
                defaultContributionAmount = 15.0,
                currency = "€",
                reminderDaysBefore = 7L,
                notificationsEnabled = true
            )
        )
        assertTrue(settingsRes.isSuccess)
        assertTrue(repo.observeSettings().first().isConfigured)

        assertTrue(
            repo.addAgent(
                Agent(fullName = "Marc Dupont", department = "Informatique", birthDay = 25, birthMonth = 12)
            ).isSuccess
        )
        assertTrue(
            repo.addAgent(
                Agent(fullName = "Sophie Bernard", department = "Finance", birthDay = 14, birthMonth = 3)
            ).isSuccess
        )

        val agents = repo.observeAgents().first()
        assertEquals(2, agents.size)

        val celebrated = agents.first { it.fullName == "Marc Dupont" }
        val campaignId = repo.openOrSyncCampaign(
            celebratedAgent = celebrated,
            allAgents = agents,
            celebrationYear = 2026,
            imposedAmount = 15.0,
            currency = "€"
        ).getOrThrow()

        val contribs = repo.observeContributions(userId, campaignId).first()
        assertEquals(1, contribs.size)
        assertEquals("Sophie Bernard", contribs.first().contributorName)
        assertEquals(15.0, contribs.first().amountImposed, 0.01)

        // Bulk deactivate & reactivate agents
        assertTrue(repo.setAllAgentsActive(false).isSuccess)
        assertTrue(repo.observeAgents().first().all { !it.active })
        assertTrue(repo.setAllAgentsActive(true).isSuccess)
        assertTrue(repo.observeAgents().first().all { it.active })

        // Bulk close campaigns
        assertTrue(repo.closeAllActiveCampaigns().isSuccess)
        assertEquals("CELEBRATED", repo.observeBirthdayEvents().first().first().status)

        // Clear campaigns while keeping agents
        assertTrue(repo.clearCampaignsAndContributions().isSuccess)
        assertTrue(repo.observeBirthdayEvents().first().isEmpty())
        assertEquals(2, repo.observeAgents().first().size)

        // Clear all workspace data
        assertTrue(repo.clearAllWorkspaceData().isSuccess)
        assertTrue(repo.observeAgents().first().isEmpty())
    }

    @Test
    fun `changePassword, deleteAccount, and ThemePreferences work end-to-end`() = runBlocking {
        val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)

        val reg = authManager.registerAccount(
            method = AuthMethod.PHONE,
            rawIdentifier = "0611223344",
            password = "oldpass123",
            displayName = "Paul Moreau",
            birthDay = 5,
            birthMonth = 4,
            birthYear = currentYear - 28
        ).getOrThrow()

        // Wrong current password rejected
        assertTrue(authManager.changePassword(reg.userId, "wrong", "newpass456").isFailure)

        // Valid change password succeeds and allows sign in with new password
        assertTrue(authManager.changePassword(reg.userId, "oldpass123", "newpass456").isSuccess)
        authManager.signOut()
        assertTrue(authManager.signIn(AuthMethod.PHONE, "0611223344", "oldpass123").isFailure)
        assertTrue(authManager.signIn(AuthMethod.PHONE, "0611223344", "newpass456").isSuccess)

        // Theme preferences persist across instances
        val themePrefs = com.example.ui.theme.ThemePreferences(context)
        themePrefs.setThemeMode(com.example.ui.theme.AppThemeMode.DARK)
        assertEquals(
            com.example.ui.theme.AppThemeMode.DARK,
            com.example.ui.theme.ThemePreferences(context).themeMode.value
        )

        // Delete account requires correct password and removes account + session
        assertTrue(authManager.deleteAccount(reg.userId, "wrong").isFailure)
        assertNotNull(authManager.session.value)
        assertTrue(authManager.deleteAccount(reg.userId, "newpass456").isSuccess)
        assertNull(authManager.session.value)
        assertNull(db.annivDao().findAccountById(reg.userId))
    }
}
