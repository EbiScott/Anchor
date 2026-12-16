package com.ebiscott.anchor.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionAlarmPlannerTest {
    private val minute = 60_000L
    private val start = 1_000_000L

    private fun session(durationMinutes: Int): ActiveSession =
        ActiveSession(
            id = "session-1",
            label = "Deep work",
            intention = "Finish draft",
            plannedMs = durationMinutes * minute,
            startedAtWallMs = 5_000_000L,
            startedAtElapsedMs = start,
            endsAtWallMs = 5_000_000L + durationMinutes * minute,
            endsAtElapsedMs = start + durationMinutes * minute
        )

    private fun alarm(
        session: ActiveSession,
        nowOffsetMinutes: Int
    ): SessionAlarmTarget? =
        nextSessionAlarm(session, start + nowOffsetMinutes * minute)

    private fun assertMilestone(
        expectedKind: MilestoneKind,
        expectedMinutes: Int,
        expectedOffsetMinutes: Int,
        actual: SessionAlarmTarget?
    ) {
        val alert = actual as SessionAlarmTarget.MilestoneAlert
        assertEquals(expectedKind, alert.milestone.kind)
        assertEquals(expectedMinutes, alert.milestone.minutes)
        assertEquals(start + expectedOffsetMinutes * minute, alert.milestone.atElapsedMs)
    }

    @Test
    fun nextAlarmIsFirstUpcomingMilestone() {
        assertMilestone(
            MilestoneKind.ELAPSED,
            15,
            15,
            alarm(session(60), nowOffsetMinutes = 0)
        )
        assertMilestone(
            MilestoneKind.ENDING,
            5,
            55,
            alarm(session(60), nowOffsetMinutes = 50)
        )
    }

    @Test
    fun sessionEndBecomesNextAlarmAfterLastMilestone() {
        val actual = alarm(session(60), nowOffsetMinutes = 55)
        val end = actual as SessionAlarmTarget.SessionEnd
        assertEquals(start + 60 * minute, end.atElapsedMs)
    }

    @Test
    fun sessionEndBecomesNextAlarmBeforeExpiry() {
        val actual = alarm(session(60), nowOffsetMinutes = 59)
        val end = actual as SessionAlarmTarget.SessionEnd
        assertEquals(start + 60 * minute, end.atElapsedMs)
    }

    @Test
    fun expiredSessionHasNoNextAlarm() {
        assertNull(alarm(session(60), nowOffsetMinutes = 60))
        assertNull(alarm(session(60), nowOffsetMinutes = 90))
    }

    @Test
    fun shortSessionSchedulesOnlyRemainingAlertThenEnd() {
        assertMilestone(
            MilestoneKind.ENDING,
            5,
            10,
            alarm(session(15), nowOffsetMinutes = 0)
        )
        val end = alarm(session(15), nowOffsetMinutes = 10) as SessionAlarmTarget.SessionEnd
        assertEquals(start + 15 * minute, end.atElapsedMs)
    }

    @Test
    fun extendedSessionRecomputesNextAlarm() {
        val original = session(45)
        val extended = original.copy(
            endsAtElapsedMs = original.endsAtElapsedMs + 15 * minute,
            endsAtWallMs = original.endsAtWallMs + 15 * minute,
            extensionsUsed = 1
        )
        assertMilestone(
            MilestoneKind.ELAPSED,
            30,
            30,
            nextSessionAlarm(extended, start + 20 * minute)
        )
    }
}
