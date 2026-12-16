package com.ebiscott.anchor.domain

data class ClockReading(
    val wallTimeMs: Long,
    val elapsedRealtimeMs: Long,
    val bootCount: Int
)

data class SessionDraft(
    val id: String,
    val label: String,
    val intention: String = "",
    val plannedMs: Long,
    val bagId: Long? = null
)

data class ActiveSession(
    val id: String,
    val label: String,
    val intention: String,
    val plannedMs: Long,
    val startedAtWallMs: Long,
    val startedAtElapsedMs: Long,
    val endsAtWallMs: Long,
    val endsAtElapsedMs: Long,
    val extensionsUsed: Int = 0,
    val bagId: Long? = null,
    val bootCount: Int? = null
)

data class SessionConfig(
    val extensionMs: Long = 15 * 60_000L,
    val maxExtensions: Int = 4,
    val milestones: MilestoneConfig = MilestoneConfig()
)

sealed interface SessionState {
    data object Idle : SessionState
    data class Arming(val draft: SessionDraft) : SessionState
    data class Running(val session: ActiveSession) : SessionState
    data class Completed(
        val session: ActiveSession,
        val endedAtWallMs: Long,
        val endedAtElapsedMs: Long
    ) : SessionState
    data class Aborted(
        val session: ActiveSession,
        val endedAtWallMs: Long,
        val endedAtElapsedMs: Long
    ) : SessionState
}

fun ActiveSession.remainingMs(nowElapsedRealtimeMs: Long): Long =
    (endsAtElapsedMs - nowElapsedRealtimeMs).coerceAtLeast(0L)

val ActiveSession.totalDurationMs: Long
    get() = endsAtElapsedMs - startedAtElapsedMs

object SessionStateMachine {
    fun arm(draft: SessionDraft): SessionState.Arming {
        require(draft.plannedMs > 0L)
        return SessionState.Arming(draft)
    }

    fun start(state: SessionState.Arming, now: ClockReading): SessionState.Running {
        val draft = state.draft
        val endsAtElapsedMs = now.elapsedRealtimeMs + draft.plannedMs
        val endsAtWallMs = now.wallTimeMs + draft.plannedMs
        val session = ActiveSession(
            id = draft.id,
            label = draft.label,
            intention = draft.intention,
            plannedMs = draft.plannedMs,
            startedAtWallMs = now.wallTimeMs,
            startedAtElapsedMs = now.elapsedRealtimeMs,
            endsAtWallMs = endsAtWallMs,
            endsAtElapsedMs = endsAtElapsedMs,
            bagId = draft.bagId,
            bootCount = now.bootCount
        )
        return SessionState.Running(session)
    }

    fun canExtend(state: SessionState.Running, config: SessionConfig = SessionConfig()): Boolean =
        state.session.extensionsUsed < config.maxExtensions

    fun extend(
        state: SessionState.Running,
        config: SessionConfig = SessionConfig()
    ): SessionState.Running {
        if (!canExtend(state, config)) return state
        val session = state.session
        return SessionState.Running(
            session.copy(
                endsAtElapsedMs = session.endsAtElapsedMs + config.extensionMs,
                endsAtWallMs = session.endsAtWallMs + config.extensionMs,
                extensionsUsed = session.extensionsUsed + 1
            )
        )
    }

    fun sync(state: SessionState.Running, now: ClockReading): SessionState {
        val session = state.session
        val totalMs = session.totalDurationMs

        if (now.bootCount == session.bootCount) {
            if (now.elapsedRealtimeMs >= session.endsAtElapsedMs) {
                return SessionState.Completed(
                    session = session,
                    endedAtWallMs = wallAtElapsed(now, session.endsAtElapsedMs),
                    endedAtElapsedMs = session.endsAtElapsedMs
                )
            }
            return SessionState.Running(
                session.copy(endsAtWallMs = wallAtElapsed(now, session.endsAtElapsedMs))
            )
        }

        if (totalMs <= 0L) {
            return SessionState.Completed(
                session = session,
                endedAtWallMs = session.endsAtWallMs,
                endedAtElapsedMs = session.endsAtElapsedMs
            )
        }

        val elapsedSinceStart = (now.wallTimeMs - session.startedAtWallMs).coerceIn(0L, totalMs)
        if (elapsedSinceStart >= totalMs) {
            return SessionState.Completed(
                session = session,
                endedAtWallMs = session.endsAtWallMs,
                endedAtElapsedMs = session.endsAtElapsedMs
            )
        }

        val remainingMs = totalMs - elapsedSinceStart
        return SessionState.Running(
            session.copy(
                startedAtElapsedMs = now.elapsedRealtimeMs - elapsedSinceStart,
                endsAtElapsedMs = now.elapsedRealtimeMs + remainingMs,
                bootCount = now.bootCount
            )
        )
    }

    fun abort(state: SessionState.Running, now: ClockReading): SessionState.Aborted =
        SessionState.Aborted(
            session = state.session,
            endedAtWallMs = now.wallTimeMs,
            endedAtElapsedMs = now.elapsedRealtimeMs
        )

    private fun wallAtElapsed(now: ClockReading, atElapsedMs: Long): Long =
        now.wallTimeMs + (atElapsedMs - now.elapsedRealtimeMs)
}
