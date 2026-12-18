package com.example.notifications

import android.content.Context
import com.example.data.model.Agent
import com.example.data.model.WorkspaceSettings
import org.json.JSONArray
import org.json.JSONObject

data class CachedAgentReminder(
    val id: String,
    val fullName: String,
    val department: String,
    val birthDay: Int,
    val birthMonth: Int,
    val active: Boolean,
)

data class CachedReminderSnapshot(
    val companyName: String,
    val notificationsEnabled: Boolean,
    val reminderDaysBefore: Int,
    val defaultAmount: Double,
    val currency: String,
    val agents: List<CachedAgentReminder>,
)

object ReminderCache {
    private const val PREFS_NAME = "annivequipe_reminders"
    private const val KEY_SNAPSHOT = "snapshot_json"
    private const val KEY_NOTIFIED_PREFIX = "notified_"

    fun saveSnapshot(
        context: Context,
        settings: WorkspaceSettings,
        agents: List<Agent>,
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val arr = JSONArray()
        agents.filter { it.active && it.id.isNotBlank() }.forEach { agent ->
            arr.put(
                JSONObject().apply {
                    put("id", agent.id)
                    put("fullName", agent.fullName)
                    put("department", agent.department)
                    put("birthDay", agent.birthDay.toInt())
                    put("birthMonth", agent.birthMonth.toInt())
                    put("active", agent.active)
                }
            )
        }
        val root = JSONObject().apply {
            put("companyName", settings.companyName)
            put("notificationsEnabled", settings.notificationsEnabled)
            put("reminderDaysBefore", settings.reminderDaysBefore.toInt())
            put("defaultAmount", settings.defaultContributionAmount)
            put("currency", settings.currency)
            put("agents", arr)
        }
        prefs.edit().putString(KEY_SNAPSHOT, root.toString()).apply()
    }

    fun readSnapshot(context: Context): CachedReminderSnapshot? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SNAPSHOT, null) ?: return null
        return try {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("agents") ?: JSONArray()
            val agents = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        CachedAgentReminder(
                            id = obj.optString("id"),
                            fullName = obj.optString("fullName"),
                            department = obj.optString("department"),
                            birthDay = obj.optInt("birthDay", 1),
                            birthMonth = obj.optInt("birthMonth", 1),
                            active = obj.optBoolean("active", true)
                        )
                    )
                }
            }
            CachedReminderSnapshot(
                companyName = root.optString("companyName", "Mon Entreprise"),
                notificationsEnabled = root.optBoolean("notificationsEnabled", true),
                reminderDaysBefore = root.optInt("reminderDaysBefore", 7),
                defaultAmount = root.optDouble("defaultAmount", 10.0),
                currency = root.optString("currency", "€"),
                agents = agents
            )
        } catch (_: Exception) {
            null
        }
    }

    fun wasAlreadyNotified(context: Context, key: String): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean("$KEY_NOTIFIED_PREFIX$key", false)
    }

    fun markNotified(context: Context, key: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean("$KEY_NOTIFIED_PREFIX$key", true).apply()
    }

    fun clearAll(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }
}
