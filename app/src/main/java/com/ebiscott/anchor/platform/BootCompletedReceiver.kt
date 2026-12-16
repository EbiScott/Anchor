package com.ebiscott.anchor.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ebiscott.anchor.data.SharedPreferencesSessionStore
import com.ebiscott.anchor.domain.SessionState

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val state = SharedPreferencesSessionStore(context).load()
        if (state is SessionState.Running) {
            val serviceIntent = Intent(context, SessionService::class.java)
                .setAction(SessionService.ACTION_RESTORE)
            context.startForegroundService(serviceIntent)
        }
    }
}
