package com.ebiscott.anchor.domain

sealed interface SessionAlarmTarget {
    data class MilestoneAlert(val milestone: Milestone) : SessionAlarmTarget
    data class SessionEnd(val atElapsedMs: Long) : SessionAlarmTarget
}

fun nextSessionAlarm(
    session: ActiveSession,
    nowElapsedMs: Long,
    config: SessionConfig = SessionConfig()
): SessionAlarmTarget? {
    if (nowElapsedMs >= session.endsAtElapsedMs) return null
    val nextMilestone = MilestonePlanner.plan(session, nowElapsedMs, config.milestones).firstOrNull()
    return if (nextMilestone != null && nextMilestone.atElapsedMs < session.endsAtElapsedMs) {
        SessionAlarmTarget.MilestoneAlert(nextMilestone)
    } else {
        SessionAlarmTarget.SessionEnd(session.endsAtElapsedMs)
    }
}
