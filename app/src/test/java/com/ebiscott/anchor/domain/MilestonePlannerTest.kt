package com.ebiscott.anchor.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MilestonePlannerTest {
    private val minute = 60_000L
    private val start = 1_000_000L

    private fun session(durationMinutes: Int, extensionsUsed: Int = 0): ActiveSession =
        ActiveSession(
            id = "session-1",
            label = "Deep work",
            intention = "Finish draft",
            plannedMs = durationMinutes * minute,
            startedAtWallMs = 5_000_000L,
            startedAtElapsedMs = start,
            endsAtWallMs = 5_000_000L + durationMinutes * minute,
            endsAtElapsedMs = start + durationMinutes * minute,
            extensionsUsed = extensionsUsed
        )

    private fun describe(
        session: ActiveSession,
        nowOffsetMinutes: Int = 0,
        config: MilestoneConfig = MilestoneConfig()
    ): List<String> =
        MilestonePlanner.plan(session, start + nowOffsetMinutes * minute, config)
            .map { "${it.kind} ${it.minutes} @${(it.atElapsedMs - start) / minute}" }

    @Test
    fun sixtyMinuteSessionGetsElapsedAndEndingAlerts() {
        assertEquals(
            listOf(
                "ELAPSED 15 @15",
                "ELAPSED 30 @30",
                "ELAPSED 45 @45",
                "ENDING 5 @55"
            ),
            describe(session(60))
        )
    }

    @Test
    fun sessionsUnderTwentyMinutesGetOnlyRemainingAlert() {
        assertEquals(listOf("ENDING 5 @10"), describe(session(15)))
    }

    @Test
    fun twentyMinuteSessionSkipsElapsedMilestoneOnEndAlert() {
        assertEquals(listOf("ENDING 5 @15"), describe(session(20)))
    }

    @Test
    fun elapsedMilestoneWithinTwoMinutesOfEndingAlertIsSkipped() {
        assertEquals(
            listOf("ELAPSED 15 @15", "ELAPSED 30 @30", "ENDING 5 @43"),
            describe(session(48))
        )
        assertEquals(
            listOf("ELAPSED 15 @15", "ELAPSED 30 @30", "ENDING 5 @45"),
            describe(session(50))
        )
    }

    @Test
    fun sessionShorterThanEndingAlertHasNoMilestones() {
        assertEquals(emptyList<String>(), describe(session(3)))
        assertEquals(emptyList<String>(), describe(session(5)))
    }

    @Test
    fun pastMilestonesAreExcluded() {
        assertEquals(
            listOf("ELAPSED 30 @30", "ELAPSED 45 @45", "ENDING 5 @55"),
            describe(session(60), nowOffsetMinutes = 20)
        )
    }

    @Test
    fun extensionsRecomputeFutureMilestones() {
        val original = session(45)
        val extended = original.copy(
            endsAtElapsedMs = original.endsAtElapsedMs + 15 * minute,
            endsAtWallMs = original.endsAtWallMs + 15 * minute,
            extensionsUsed = 1
        )

        assertEquals(
            listOf("ELAPSED 30 @30", "ELAPSED 45 @45", "ENDING 5 @55"),
            describe(extended, nowOffsetMinutes = 20)
        )
    }

    @Test
    fun optionalRemainingAlertsAreScheduled() {
        assertEquals(
            listOf(
                "ELAPSED 15 @15",
                "ELAPSED 30 @30",
                "ELAPSED 45 @45",
                "ENDING 10 @50",
                "ENDING 5 @55"
            ),
            describe(session(60), config = MilestoneConfig(remainingAlertMinutes = listOf(10, 5)))
        )
    }
}
