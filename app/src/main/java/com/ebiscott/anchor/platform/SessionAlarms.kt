package com.ebiscott.anchor.platform

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import com.ebiscott.anchor.domain.MilestoneKind
import com.ebiscott.anchor.domain.SessionAlarmTarget
import com.ebiscott.anchor.domain.SessionConfig
import com.ebiscott.anchor.domain.SessionState
import com.ebiscott.anchor.domain.nextSessionAlarm

object SessionAlarms {
    const val ACTION_SESSION_ALARM = "com.ebiscott.anchor.action.SESSION_ALARM"
    const val EXTRA_TARGET = "target"
    const val EXTRA_KIND = "milestone_kind"
    const val EXTRA_MINUTES = "milestone_minutes"
    const val EXTRA_AT_ELAPSED_MS = "at_elapsed_ms"
    const val TARGET_MILESTONE = "milestone"
    const val TARGET_END = "end"

    private const val REQUEST_CODE = 9001

    fun scheduleNext(
        context: Context,
        state: SessionState,
        nowElapsedMs: Long = SystemClock.elapsedRealtime(),
        notBeforeElapsedMs: Long? = null,
        config: SessionConfig = SessionConfig()
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (state !is SessionState.Running) {
            cancel(context)
            return
        }

        val effectiveNow = maxOf(nowElapsedMs, notBeforeElapsedMs ?: Long.MIN_VALUE)
        val target = nextSessionAlarm(state.session, effectiveNow, config)
        if (target == null) {
            cancel(context)
            return
        }

        cancel(context)
        val atElapsedMs: Long
        val intent = Intent(context, SessionAlarmReceiver::class.java).apply {
            action = ACTION_SESSION_ALARM
        }
        when (target) {
            is SessionAlarmTarget.MilestoneAlert -> {
                atElapsedMs = target.milestone.atElapsedMs
                intent.putExtra(EXTRA_TARGET, TARGET_MILESTONE)
                    .putExtra(EXTRA_KIND, target.milestone.kind.name)
                    .putExtra(EXTRA_MINUTES, target.milestone.minutes)
                    .putExtra(EXTRA_AT_ELAPSED_MS, atElapsedMs)
            }
            is SessionAlarmTarget.SessionEnd -> {
                atElapsedMs = target.atElapsedMs
                intent.putExtra(EXTRA_TARGET, TARGET_END)
                    .putExtra(EXTRA_AT_ELAPSED_MS, atElapsedMs)
            }
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val canScheduleExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()
        try {
            if (canScheduleExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    atElapsedMs,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    atElapsedMs,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                atElapsedMs,
                pendingIntent
            )
        }
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, SessionAlarmReceiver::class.java).apply {
            action = ACTION_SESSION_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun kindFromName(name: String?): MilestoneKind? = when (name) {
        MilestoneKind.ELAPSED.name -> MilestoneKind.ELAPSED
        MilestoneKind.ENDING.name -> MilestoneKind.ENDING
        else -> null
    }
}
