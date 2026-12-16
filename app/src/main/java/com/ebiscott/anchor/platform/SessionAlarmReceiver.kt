package com.ebiscott.anchor.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class SessionAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != SessionAlarms.ACTION_SESSION_ALARM) return
        val serviceIntent = Intent(context, SessionService::class.java).apply {
            action = SessionService.ACTION_ALARM
            putExtra(SessionAlarms.EXTRA_TARGET, intent.getStringExtra(SessionAlarms.EXTRA_TARGET))
            putExtra(SessionAlarms.EXTRA_KIND, intent.getStringExtra(SessionAlarms.EXTRA_KIND))
            putExtra(SessionAlarms.EXTRA_MINUTES, intent.getIntExtra(SessionAlarms.EXTRA_MINUTES, -1))
            putExtra(
                SessionAlarms.EXTRA_AT_ELAPSED_MS,
                intent.getLongExtra(SessionAlarms.EXTRA_AT_ELAPSED_MS, -1L)
            )
        }
        context.startForegroundService(serviceIntent)
    }
}
