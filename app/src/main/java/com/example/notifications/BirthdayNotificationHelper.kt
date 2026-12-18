package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.BirthdayDateUtils

object BirthdayNotificationHelper {
    const val CHANNEL_COTISATIONS = "annivequipe_cotisations"
    const val CHANNEL_BIRTHDAY = "annivequipe_jour_j"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val cotisationChannel = NotificationChannel(
                CHANNEL_COTISATIONS,
                context.getString(R.string.notif_channel_cotisations_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_cotisations_desc)
            }

            val birthdayChannel = NotificationChannel(
                CHANNEL_BIRTHDAY,
                context.getString(R.string.notif_channel_birthday_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_birthday_desc)
            }

            manager.createNotificationChannel(cotisationChannel)
            manager.createNotificationChannel(birthdayChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    private fun contentPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showContributionReminder(
        context: Context,
        agentName: String,
        department: String,
        daysLeft: Int,
        imposedAmount: Double,
        currency: String,
        notificationId: Int,
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)

        val formattedAmount = BirthdayDateUtils.formatAmount(imposedAmount, currency)
        val timingText = if (daysLeft == 7) "dans 1 semaine" else "dans $daysLeft jours"
        val title = "Cotisation J-$daysLeft • $agentName"
        val body = "L'anniversaire de $agentName ($department) est $timingText. Cotisation imposée : $formattedAmount par agent."

        val notification = NotificationCompat.Builder(context, CHANNEL_COTISATIONS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent(context))
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
        return true
    }

    fun showBirthdayTodayNotification(
        context: Context,
        agentName: String,
        department: String,
        notificationId: Int,
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)

        val title = "Joyeux anniversaire à $agentName !"
        val body = "C'est aujourd'hui l'anniversaire de $agentName ($department). Vérifiez la remise du cadeau et la fête d'équipe !"

        val notification = NotificationCompat.Builder(context, CHANNEL_BIRTHDAY)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent(context))
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
        return true
    }

    fun showTestNotification(
        context: Context,
        companyName: String,
        imposedAmount: Double,
        currency: String,
    ): Boolean {
        return showContributionReminder(
            context = context,
            agentName = "Équipe $companyName",
            department = "Rappel test",
            daysLeft = 7,
            imposedAmount = imposedAmount,
            currency = currency,
            notificationId = 9001
        )
    }
}
