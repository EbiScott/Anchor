package com.ebiscott.anchor.platform

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.ebiscott.anchor.data.DailyFocusStore
import com.ebiscott.anchor.data.SessionStore
import com.ebiscott.anchor.data.SharedPreferencesSessionStore
import com.ebiscott.anchor.domain.ActiveSession
import com.ebiscott.anchor.domain.ClockReading
import com.ebiscott.anchor.domain.MilestoneKind
import com.ebiscott.anchor.domain.MilestonePlanner
import com.ebiscott.anchor.domain.SessionConfig
import com.ebiscott.anchor.domain.SessionDraft
import com.ebiscott.anchor.domain.SessionState
import com.ebiscott.anchor.domain.SessionStateMachine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class SessionRepository private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val store: SessionStore = SharedPreferencesSessionStore(appContext)
    private val dailyStore = DailyFocusStore(appContext)
    private val _state = MutableStateFlow(store.load())

    val state: StateFlow<SessionState> = _state.asStateFlow()
    val config: SessionConfig = SessionConfig()

    fun clock(): ClockReading = ClockReading(
        wallTimeMs = System.currentTimeMillis(),
        elapsedRealtimeMs = SystemClock.elapsedRealtime(),
        bootCount = Settings.Global.getInt(
            appContext.contentResolver,
            Settings.Global.BOOT_COUNT,
            -1
        )
    )

    @Synchronized
    fun syncNow(rescheduleIfRunning: Boolean = false): SessionState {
        val current = _state.value
        val synced = if (current is SessionState.Running) {
            SessionStateMachine.sync(current, clock())
        } else {
            current
        }
        if (synced != current) {
            _state.value = synced
            store.save(synced)
            if (synced is SessionState.Completed) {
                dailyStore.recordCompleted(synced.session, synced.endedAtWallMs)
            }
        }
        if (synced is SessionState.Running) {
            if (rescheduleIfRunning) {
                SessionAlarms.scheduleNext(
                    context = appContext,
                    state = synced,
                    nowElapsedMs = clock().elapsedRealtimeMs,
                    config = config
                )
            }
        } else {
            SessionAlarms.cancel(appContext)
        }
        return synced
    }

    @Synchronized
    fun startSession(
        label: String,
        intention: String,
        plannedMs: Long,
        bagId: Long? = null
    ): SessionState.Running? {
        if (_state.value != SessionState.Idle) return null
        val draft = SessionDraft(
            id = UUID.randomUUID().toString(),
            label = label.trim().ifBlank { "Focus" },
            intention = intention.trim(),
            plannedMs = plannedMs,
            bagId = bagId
        )
        val running = SessionStateMachine.start(SessionStateMachine.arm(draft), clock())
        publish(running)
        return running
    }

    @Synchronized
    fun extend(): Boolean {
        val synced = syncNow(rescheduleIfRunning = false)
        if (synced !is SessionState.Running) return false
        val extended = SessionStateMachine.extend(synced, config)
        if (extended == synced) return false
        publish(extended)
        return true
    }

    @Synchronized
    fun abort(): Boolean {
        val synced = syncNow(rescheduleIfRunning = false)
        if (synced !is SessionState.Running) return false
        publish(SessionStateMachine.abort(synced, clock()))
        return true
    }

    @Synchronized
    fun acknowledgeDone() {
        val current = _state.value
        if (current is SessionState.Completed || current is SessionState.Aborted) {
            publish(SessionState.Idle)
        }
    }

    @Synchronized
    fun rescheduleNow(notBeforeElapsedMs: Long? = null) {
        val current = _state.value
        if (current is SessionState.Running) {
            SessionAlarms.scheduleNext(
                context = appContext,
                state = current,
                nowElapsedMs = clock().elapsedRealtimeMs,
                notBeforeElapsedMs = notBeforeElapsedMs,
                config = config
            )
        } else {
            SessionAlarms.cancel(appContext)
        }
    }

    fun isMilestoneScheduled(
        session: ActiveSession,
        atElapsedMs: Long,
        kind: MilestoneKind,
        minutes: Int
    ): Boolean {
        if (atElapsedMs <= 0L) return false
        return MilestonePlanner.plan(session, atElapsedMs - 1L, config.milestones)
            .any { it.atElapsedMs == atElapsedMs && it.kind == kind && it.minutes == minutes }
    }

    fun minutesToday(): Int = dailyStore.minutesToday()

    private fun publish(newState: SessionState) {
        val previous = _state.value
        _state.value = newState
        store.save(newState)
        if (newState is SessionState.Completed &&
            (previous !is SessionState.Completed || previous.session.id != newState.session.id)
        ) {
            dailyStore.recordCompleted(newState.session, newState.endedAtWallMs)
        }
        if (newState is SessionState.Running) {
            SessionAlarms.scheduleNext(
                context = appContext,
                state = newState,
                nowElapsedMs = clock().elapsedRealtimeMs,
                config = config
            )
        } else {
            SessionAlarms.cancel(appContext)
        }
    }

    companion object {
        @Volatile
        private var instance: SessionRepository? = null

        fun get(context: Context): SessionRepository {
            val existing = instance
            if (existing != null) return existing
            return synchronized(this) {
                instance ?: SessionRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
