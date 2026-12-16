package com.ebiscott.anchor.data

import android.content.Context
import android.content.SharedPreferences
import com.ebiscott.anchor.domain.ActiveSession
import com.ebiscott.anchor.domain.SessionState

interface SessionStore {
    fun load(): SessionState
    fun save(state: SessionState)
}

class SharedPreferencesSessionStore(context: Context) : SessionStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): SessionState {
        val status = prefs.getString(KEY_STATUS, null) ?: return SessionState.Idle
        return runCatching {
            when (status) {
                STATUS_RUNNING -> SessionState.Running(readSession())
                STATUS_COMPLETED -> SessionState.Completed(
                    session = readSession(),
                    endedAtWallMs = prefs.getLong(KEY_ENDED_AT_WALL, 0L),
                    endedAtElapsedMs = prefs.getLong(KEY_ENDED_AT_ELAPSED, 0L)
                )
                STATUS_ABORTED -> SessionState.Aborted(
                    session = readSession(),
                    endedAtWallMs = prefs.getLong(KEY_ENDED_AT_WALL, 0L),
                    endedAtElapsedMs = prefs.getLong(KEY_ENDED_AT_ELAPSED, 0L)
                )
                else -> SessionState.Idle
            }
        }.getOrDefault(SessionState.Idle)
    }

    override fun save(state: SessionState) {
        val editor = prefs.edit().clear()
        when (state) {
            SessionState.Idle -> Unit
            is SessionState.Running -> {
                editor.putString(KEY_STATUS, STATUS_RUNNING)
                writeSession(editor, state.session)
            }
            is SessionState.Completed -> {
                editor.putString(KEY_STATUS, STATUS_COMPLETED)
                writeSession(editor, state.session)
                editor.putLong(KEY_ENDED_AT_WALL, state.endedAtWallMs)
                editor.putLong(KEY_ENDED_AT_ELAPSED, state.endedAtElapsedMs)
            }
            is SessionState.Aborted -> {
                editor.putString(KEY_STATUS, STATUS_ABORTED)
                writeSession(editor, state.session)
                editor.putLong(KEY_ENDED_AT_WALL, state.endedAtWallMs)
                editor.putLong(KEY_ENDED_AT_ELAPSED, state.endedAtElapsedMs)
            }
            is SessionState.Arming -> error("Arming state is not persisted")
        }
        editor.commit()
    }

    private fun readSession(): ActiveSession = ActiveSession(
        id = prefs.getString(KEY_ID, null) ?: error("Missing session id"),
        label = prefs.getString(KEY_LABEL, null) ?: "Focus",
        intention = prefs.getString(KEY_INTENTION, null) ?: "",
        plannedMs = prefs.getLong(KEY_PLANNED_MS, 0L),
        startedAtWallMs = prefs.getLong(KEY_STARTED_WALL, 0L),
        startedAtElapsedMs = prefs.getLong(KEY_STARTED_ELAPSED, 0L),
        endsAtWallMs = prefs.getLong(KEY_ENDS_WALL, 0L),
        endsAtElapsedMs = prefs.getLong(KEY_ENDS_ELAPSED, 0L),
        extensionsUsed = prefs.getInt(KEY_EXTENSIONS_USED, 0),
        bagId = if (prefs.contains(KEY_BAG_ID)) prefs.getLong(KEY_BAG_ID, 0L) else null,
        bootCount = if (prefs.contains(KEY_BOOT_COUNT)) prefs.getInt(KEY_BOOT_COUNT, 0) else null
    )

    private fun writeSession(editor: SharedPreferences.Editor, session: ActiveSession) {
        editor.putString(KEY_ID, session.id)
            .putString(KEY_LABEL, session.label)
            .putString(KEY_INTENTION, session.intention)
            .putLong(KEY_PLANNED_MS, session.plannedMs)
            .putLong(KEY_STARTED_WALL, session.startedAtWallMs)
            .putLong(KEY_STARTED_ELAPSED, session.startedAtElapsedMs)
            .putLong(KEY_ENDS_WALL, session.endsAtWallMs)
            .putLong(KEY_ENDS_ELAPSED, session.endsAtElapsedMs)
            .putInt(KEY_EXTENSIONS_USED, session.extensionsUsed)
        session.bagId?.let { editor.putLong(KEY_BAG_ID, it) }
        session.bootCount?.let { editor.putInt(KEY_BOOT_COUNT, it) }
    }

    private companion object {
        const val PREFS_NAME = "anchor_session"
        const val KEY_STATUS = "status"
        const val STATUS_RUNNING = "running"
        const val STATUS_COMPLETED = "completed"
        const val STATUS_ABORTED = "aborted"
        const val KEY_ID = "id"
        const val KEY_LABEL = "label"
        const val KEY_INTENTION = "intention"
        const val KEY_PLANNED_MS = "planned_ms"
        const val KEY_STARTED_WALL = "started_wall_ms"
        const val KEY_STARTED_ELAPSED = "started_elapsed_ms"
        const val KEY_ENDS_WALL = "ends_wall_ms"
        const val KEY_ENDS_ELAPSED = "ends_elapsed_ms"
        const val KEY_EXTENSIONS_USED = "extensions_used"
        const val KEY_BAG_ID = "bag_id"
        const val KEY_BOOT_COUNT = "boot_count"
        const val KEY_ENDED_AT_WALL = "ended_at_wall_ms"
        const val KEY_ENDED_AT_ELAPSED = "ended_at_elapsed_ms"
    }
}
