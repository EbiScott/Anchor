package com.ebiscott.anchor.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionStateMachineTest {
    private val minute = 60_000L

    private fun clock(
        wallTimeMs: Long = 1_000_000L,
        elapsedRealtimeMs: Long = 10_000L,
        bootCount: Int = 1
    ) = ClockReading(wallTimeMs, elapsedRealtimeMs, bootCount)

    private fun draft(minutes: Int = 45) = SessionDraft(
        id = "session-1",
        label = "Deep work",
        intention = "Finish chapter",
        plannedMs = minutes * minute,
        bagId = 7L
    )

    private fun startRunning(
        minutes: Int = 45,
        at: ClockReading = clock()
    ): SessionState.Running {
        val armed = SessionStateMachine.arm(draft(minutes))
        return SessionStateMachine.start(armed, at)
    }

    @Test
    fun startCreatesRunningSessionFromClockReading() {
        val at = clock(wallTimeMs = 5_000_000L, elapsedRealtimeMs = 10_000L, bootCount = 3)
        val running = startRunning(45, at)

        assertEquals("session-1", running.session.id)
        assertEquals("Deep work", running.session.label)
        assertEquals("Finish chapter", running.session.intention)
        assertEquals(45 * minute, running.session.plannedMs)
        assertEquals(7L, running.session.bagId)
        assertEquals(at.wallTimeMs, running.session.startedAtWallMs)
        assertEquals(at.elapsedRealtimeMs, running.session.startedAtElapsedMs)
        assertEquals(at.wallTimeMs + 45 * minute, running.session.endsAtWallMs)
        assertEquals(at.elapsedRealtimeMs + 45 * minute, running.session.endsAtElapsedMs)
        assertEquals(0, running.session.extensionsUsed)
        assertEquals(3, running.session.bootCount)
    }

    @Test
    fun extensionAddsFifteenMinutesAndStopsAtFour() {
        val at = clock()
        var running = startRunning(45, at)

        repeat(4) { index ->
            assertTrue(SessionStateMachine.canExtend(running))
            running = SessionStateMachine.extend(running)
            assertEquals(index + 1, running.session.extensionsUsed)
        }

        assertEquals(at.elapsedRealtimeMs + 105 * minute, running.session.endsAtElapsedMs)
        assertEquals(at.wallTimeMs + 105 * minute, running.session.endsAtWallMs)
        assertFalse(SessionStateMachine.canExtend(running))
        assertEquals(running, SessionStateMachine.extend(running))
    }

    @Test
    fun wallClockChangeDoesNotAffectElapsedCountdown() {
        val at = clock(wallTimeMs = 5_000_000L, elapsedRealtimeMs = 10_000L)
        val running = startRunning(45, at)
        val shifted = ClockReading(
            wallTimeMs = at.wallTimeMs - 60 * minute,
            elapsedRealtimeMs = at.elapsedRealtimeMs + 5 * minute,
            bootCount = at.bootCount
        )

        val synced = SessionStateMachine.sync(running, shifted) as SessionState.Running

        assertEquals(at.elapsedRealtimeMs + 45 * minute, synced.session.endsAtElapsedMs)
        assertEquals(40 * minute, synced.session.remainingMs(shifted.elapsedRealtimeMs))
        assertEquals(shifted.wallTimeMs + 40 * minute, synced.session.endsAtWallMs)
    }

    @Test
    fun syncCompletesAtElapsedEndEvenIfWallClockMovedBack() {
        val at = clock(wallTimeMs = 5_000_000L, elapsedRealtimeMs = 10_000L)
        val running = startRunning(45, at)
        val shifted = ClockReading(
            wallTimeMs = at.wallTimeMs - 60 * minute,
            elapsedRealtimeMs = at.elapsedRealtimeMs + 45 * minute,
            bootCount = at.bootCount
        )

        val completed = SessionStateMachine.sync(running, shifted) as SessionState.Completed

        assertEquals(at.elapsedRealtimeMs + 45 * minute, completed.endedAtElapsedMs)
        assertEquals(shifted.wallTimeMs, completed.endedAtWallMs)
        assertEquals(running.session, completed.session)
    }

    @Test
    fun rebootRebuildsElapsedTimingFromWallClock() {
        val at = clock(wallTimeMs = 5_000_000L, elapsedRealtimeMs = 10_000L, bootCount = 1)
        val running = startRunning(60, at)
        val rebooted = ClockReading(
            wallTimeMs = at.wallTimeMs + 15 * minute,
            elapsedRealtimeMs = 2_000L,
            bootCount = 2
        )

        val recovered = SessionStateMachine.sync(running, rebooted) as SessionState.Running

        assertEquals(2, recovered.session.bootCount)
        assertEquals(rebooted.elapsedRealtimeMs - 15 * minute, recovered.session.startedAtElapsedMs)
        assertEquals(rebooted.elapsedRealtimeMs + 45 * minute, recovered.session.endsAtElapsedMs)
        assertEquals(60 * minute, recovered.session.totalDurationMs)
        assertEquals(45 * minute, recovered.session.remainingMs(rebooted.elapsedRealtimeMs))
        assertEquals(at.wallTimeMs + 60 * minute, recovered.session.endsAtWallMs)

        val next = MilestonePlanner.plan(recovered.session, rebooted.elapsedRealtimeMs)
        assertEquals(
            listOf(
                MilestoneKind.ELAPSED to 30,
                MilestoneKind.ELAPSED to 45,
                MilestoneKind.ENDING to 5
            ),
            next.map { it.kind to it.minutes }
        )
        assertEquals(rebooted.elapsedRealtimeMs + 15 * minute, next.first().atElapsedMs)
    }

    @Test
    fun rebootAfterSessionEndCompletesUsingStoredWallEnd() {
        val at = clock(wallTimeMs = 5_000_000L, elapsedRealtimeMs = 10_000L)
        val running = startRunning(60, at)
        val rebooted = ClockReading(
            wallTimeMs = at.wallTimeMs + 70 * minute,
            elapsedRealtimeMs = 10_000L,
            bootCount = 2
        )

        val completed = SessionStateMachine.sync(running, rebooted) as SessionState.Completed

        assertEquals(at.wallTimeMs + 60 * minute, completed.endedAtWallMs)
        assertEquals(at.elapsedRealtimeMs + 60 * minute, completed.endedAtElapsedMs)
    }

    @Test
    fun extensionDelaysCompletionPastOriginalEnd() {
        val at = clock()
        val original = startRunning(15, at)
        val extended = SessionStateMachine.extend(original)
        val afterOriginalEnd = ClockReading(
            wallTimeMs = at.wallTimeMs + 20 * minute,
            elapsedRealtimeMs = at.elapsedRealtimeMs + 20 * minute,
            bootCount = at.bootCount
        )

        val stillRunning = SessionStateMachine.sync(extended, afterOriginalEnd) as SessionState.Running

        assertEquals(10 * minute, stillRunning.session.remainingMs(afterOriginalEnd.elapsedRealtimeMs))
        assertEquals(at.elapsedRealtimeMs + 30 * minute, stillRunning.session.endsAtElapsedMs)
    }

    @Test
    fun abortRecordsCurrentClock() {
        val at = clock()
        val running = startRunning(45, at)
        val abortedAt = ClockReading(
            wallTimeMs = at.wallTimeMs + 10 * minute,
            elapsedRealtimeMs = at.elapsedRealtimeMs + 10 * minute,
            bootCount = at.bootCount
        )

        val aborted = SessionStateMachine.abort(running, abortedAt)

        assertEquals(abortedAt.wallTimeMs, aborted.endedAtWallMs)
        assertEquals(abortedAt.elapsedRealtimeMs, aborted.endedAtElapsedMs)
        assertEquals(running.session, aborted.session)
    }
}
