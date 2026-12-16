package com.ebiscott.anchor.platform

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ebiscott.anchor.MainActivity
import com.ebiscott.anchor.R
import com.ebiscott.anchor.domain.ActiveSession
import com.ebiscott.anchor.domain.MilestoneKind
import com.ebiscott.anchor.domain.formatClock
import com.ebiscott.anchor.domain.totalDurationMs
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object SessionNotifications {
    const val ONGOING_ID = 1001
    private const val MILESTONE_ID = 2001
    private const val COMPLETE_ID = 3001
    private const val CHANNEL_ONGOING = "anchor_session_ongoing"
    private const val CHANNEL_ALERTS = "anchor_session_alerts"
    private const val ACCENT = 0xFFF4551A.toInt()
    private val endFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val ongoing = NotificationChannel(
            CHANNEL_ONGOING,
            "Active session",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Ongoing focus session timer"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val alerts = NotificationChannel(
            CHANNEL_ALERTS,
            "Session milestones",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Elapsed and ending milestone alerts"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannels(listOf(ongoing, alerts))
    }

    fun ongoing(context: Context, session: ActiveSession, remainingMs: Long): Notification {
        val label = session.label.ifBlank { "Focus" }
        val endWallMs = System.currentTimeMillis() + remainingMs
        val builder = baseBuilder(context, CHANNEL_ONGOING)
            .setContentTitle("$label session")
            .setContentText("Ends at ${formatWallTime(endWallMs)}")
            .setWhen(endWallMs)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_STOPWATCH)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        }
        return builder.build()
    }

    fun transient(context: Context): Notification =
        baseBuilder(context, CHANNEL_ONGOING)
            .setContentTitle("Anchor")
            .setContentText("Updating session")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()

    fun milestone(
        context: Context,
        session: ActiveSession,
        kind: MilestoneKind,
        minutes: Int,
        remainingMs: Long
    ): Notification {
        val label = session.label.ifBlank { "Focus" }
        val title: String
        val body: String
        when (kind) {
            MilestoneKind.ELAPSED -> {
                title = "You're $minutes minutes in"
                body = "$label • ${formatClock(minutesUntilCeil(remainingMs))} left"
            }
            MilestoneKind.ENDING -> {
                title = "$minutes minutes left"
                body = "$label ends at ${formatWallTime(System.currentTimeMillis() + remainingMs)}"
            }
        }
        val notification = baseBuilder(context, CHANNEL_ALERTS)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(MILESTONE_ID, notification)
        return notification
    }

    fun completion(context: Context, session: ActiveSession) {
        val label = session.label.ifBlank { "Focus" }
        val minutes = (session.totalDurationMs / 60_000L).toInt().coerceAtLeast(1)
        val notification = baseBuilder(context, CHANNEL_ALERTS)
            .setContentTitle("Session complete")
            .setContentText("$label • $minutes min focused")
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(COMPLETE_ID, notification)
    }

    private fun baseBuilder(context: Context, channel: String): Notification.Builder =
        Notification.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_anchor_notice)
            .setColor(ACCENT)
            .setContentIntent(openAppIntent(context))
            .setVisibility(Notification.VISIBILITY_PUBLIC)

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun minutesUntilCeil(remainingMs: Long): Int =
        ((remainingMs.coerceAtLeast(0L) + 59_999L) / 60_000L).toInt()

    private fun formatWallTime(wallMs: Long): String =
        endFormatter.format(Instant.ofEpochMilli(wallMs).atZone(ZoneId.systemDefault()).toLocalTime())
}
