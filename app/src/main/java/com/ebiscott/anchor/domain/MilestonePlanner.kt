package com.ebiscott.anchor.domain

import kotlin.math.abs

enum class MilestoneKind {
    ELAPSED,
    ENDING
}

data class Milestone(
    val atElapsedMs: Long,
    val kind: MilestoneKind,
    val minutes: Int
)

data class MilestoneConfig(
    val elapsedIntervalMinutes: Int = 15,
    val remainingAlertMinutes: List<Int> = listOf(5),
    val skipWindowMinutes: Int = 2,
    val shortSessionThresholdMinutes: Int = 20
) {
    init {
        require(elapsedIntervalMinutes > 0)
        require(skipWindowMinutes >= 0)
        require(shortSessionThresholdMinutes >= 0)
    }
}

object MilestonePlanner {
    fun plan(
        session: ActiveSession,
        nowElapsedMs: Long,
        config: MilestoneConfig = MilestoneConfig()
    ): List<Milestone> {
        val start = session.startedAtElapsedMs
        val end = session.endsAtElapsedMs
        val durationMs = end - start
        if (durationMs <= 0L) return emptyList()

        val endAlerts = config.remainingAlertMinutes
            .distinct()
            .mapNotNull { remainingMinutes ->
                val at = end - remainingMinutes * 60_000L
                if (at > start && at < end) {
                    Milestone(atElapsedMs = at, kind = MilestoneKind.ENDING, minutes = remainingMinutes)
                } else {
                    null
                }
            }

        val elapsedAlerts = if (durationMs < config.shortSessionThresholdMinutes * 60_000L) {
            emptyList()
        } else {
            val intervalMs = config.elapsedIntervalMinutes * 60_000L
            val skipWindowMs = config.skipWindowMinutes * 60_000L
            buildList {
                var at = start + intervalMs
                var minutes = config.elapsedIntervalMinutes
                while (at < end) {
                    val nearEndAlert = endAlerts.any { alert -> abs(alert.atElapsedMs - at) <= skipWindowMs }
                    if (!nearEndAlert) {
                        add(Milestone(atElapsedMs = at, kind = MilestoneKind.ELAPSED, minutes = minutes))
                    }
                    at += intervalMs
                    minutes += config.elapsedIntervalMinutes
                }
            }
        }

        return (elapsedAlerts + endAlerts)
            .filter { milestone -> milestone.atElapsedMs > nowElapsedMs }
            .sortedWith(compareBy<Milestone> { it.atElapsedMs }.thenBy { it.kind.ordinal })
    }
}
