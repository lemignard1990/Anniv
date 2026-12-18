package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.model.BirthdayDateUtils
import java.util.concurrent.TimeUnit

class BirthdayReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val snapshot = ReminderCache.readSnapshot(applicationContext) ?: return Result.success()
        if (!snapshot.notificationsEnabled) return Result.success()
        if (!BirthdayNotificationHelper.hasNotificationPermission(applicationContext)) {
            return Result.success()
        }

        snapshot.agents.filter { it.active }.forEach { agent ->
            val (daysUntil, year) = BirthdayDateUtils.nextBirthdayInfo(
                birthDay = agent.birthDay,
                birthMonth = agent.birthMonth
            )
            val eventKey = BirthdayDateUtils.deterministicEventId(agent.id, year)

            if (daysUntil in 1..snapshot.reminderDaysBefore) {
                val j7Key = "${eventKey}_j7"
                if (!ReminderCache.wasAlreadyNotified(applicationContext, j7Key)) {
                    val sent = BirthdayNotificationHelper.showContributionReminder(
                        context = applicationContext,
                        agentName = agent.fullName,
                        department = agent.department,
                        daysLeft = daysUntil,
                        imposedAmount = snapshot.defaultAmount,
                        currency = snapshot.currency,
                        notificationId = eventKey.hashCode()
                    )
                    if (sent) ReminderCache.markNotified(applicationContext, j7Key)
                }
            } else if (daysUntil == 0) {
                val j0Key = "${eventKey}_j0"
                if (!ReminderCache.wasAlreadyNotified(applicationContext, j0Key)) {
                    val sent = BirthdayNotificationHelper.showBirthdayTodayNotification(
                        context = applicationContext,
                        agentName = agent.fullName,
                        department = agent.department,
                        notificationId = (eventKey.hashCode() xor 0x5555)
                    )
                    if (sent) ReminderCache.markNotified(applicationContext, j0Key)
                }
            }
        }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "annivequipe_daily_birthday_reminders"

        fun scheduleDaily(context: Context) {
            val request = PeriodicWorkRequestBuilder<BirthdayReminderWorker>(
                12, TimeUnit.HOURS
            ).build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
