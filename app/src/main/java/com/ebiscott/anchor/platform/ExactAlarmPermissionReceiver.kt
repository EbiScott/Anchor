package com.ebiscott.anchor.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ebiscott.anchor.data.SharedPreferencesSessionStore
import com.ebiscott.anchor.domain.SessionState

class ExactAlarmPermissionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED) return
        val state = SharedPreferencesSessionStore(context).load()
        if (state is SessionState.Running) {
            val serviceIntent = Intent(context, SessionService::class.java)
                .setAction(SessionService.ACTION_RESCHEDULE)
            context.startForegroundService(serviceIntent)
        }
    }

    private companion object {
        const val ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED =
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
    }
}
