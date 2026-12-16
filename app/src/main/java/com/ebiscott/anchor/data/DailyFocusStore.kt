package com.ebiscott.anchor.data

import android.content.Context
import com.ebiscott.anchor.domain.ActiveSession
import com.ebiscott.anchor.domain.totalDurationMs
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class DailyFocusStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun recordCompleted(session: ActiveSession, endedAtWallMs: Long) {
        if (prefs.getString(KEY_LAST_SESSION_ID, null) == session.id) return
        val day = Instant.ofEpochMilli(endedAtWallMs)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .toString()
        val previousMinutes = if (prefs.getString(KEY_DAY, null) == day) {
            prefs.getInt(KEY_MINUTES, 0)
        } else {
            0
        }
        val sessionMinutes = (session.totalDurationMs / 60_000L).toInt().coerceAtLeast(1)
        prefs.edit()
            .putString(KEY_DAY, day)
            .putInt(KEY_MINUTES, previousMinutes + sessionMinutes)
            .putString(KEY_LAST_SESSION_ID, session.id)
            .apply()
    }

    fun minutesToday(): Int {
        val today = LocalDate.now().toString()
        if (prefs.getString(KEY_DAY, null) != today) return 0
        return prefs.getInt(KEY_MINUTES, 0)
    }

    private companion object {
        const val PREFS_NAME = "anchor_daily_focus"
        const val KEY_DAY = "day"
        const val KEY_MINUTES = "minutes"
        const val KEY_LAST_SESSION_ID = "last_session_id"
    }
}
