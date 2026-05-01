package com.regan.crowdpulse.notifications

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
import com.regan.crowdpulse.MainActivity
import com.regan.crowdpulse.R
import com.regan.crowdpulse.model.CrowdSnapshot
import com.regan.crowdpulse.model.CrowdStatus

class CrowdNotificationManager(private val context: Context) {
    fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notification_channel_description)
        }

        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(channel)
    }

    fun maybeNotifyStatusChange(
        previous: CrowdSnapshot,
        current: CrowdSnapshot,
        lastAlertedStatus: CrowdStatus?,
        alertsEnabled: Boolean,
    ): CrowdStatus? {
        if (!alertsEnabled || !hasNotificationPermission()) return lastAlertedStatus

        if (current.status == CrowdStatus.STEADY) {
            return null
        }

        val thresholdChanged = previous.status != current.status &&
            current.status != lastAlertedStatus

        val scoreShift = kotlin.math.abs(current.score - previous.score)
        if (!thresholdChanged || scoreShift < 8) {
            return lastAlertedStatus
        }

        notifyStatus(current)
        return current.status
    }

    private fun notifyStatus(snapshot: CrowdSnapshot) {
        val message = when (snapshot.status) {
            CrowdStatus.BUSY -> context.getString(
                R.string.notification_busy_body,
                snapshot.score,
            )

            CrowdStatus.QUIET -> context.getString(
                R.string.notification_quiet_body,
                snapshot.score,
            )

            CrowdStatus.STEADY -> return
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            1001,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_crowdpulse)
            .setContentTitle(context.getString(R.string.notification_title))
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    private fun hasNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED

    companion object {
        private const val CHANNEL_ID = "crowd_pulse_alerts"
        private const val NOTIFICATION_ID = 42
    }
}
