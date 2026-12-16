package com.ebiscott.anchor.platform

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.SystemClock
import com.ebiscott.anchor.domain.SessionState
import com.ebiscott.anchor.domain.remainingMs

class SessionService : Service() {
    private lateinit var repository: SessionRepository
    private lateinit var haptics: Haptics

    override fun onCreate() {
        super.onCreate()
        SessionNotifications.createChannels(this)
        repository = SessionRepository.get(applicationContext)
        haptics = Haptics(applicationContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val current = repository.state.value
        val initialNotification = if (current is SessionState.Running) {
            SessionNotifications.ongoing(
                this,
                current.session,
                current.session.remainingMs(SystemClock.elapsedRealtime())
            )
        } else {
            SessionNotifications.transient(this)
        }
        startForeground(SessionNotifications.ONGOING_ID, initialNotification)

        when (intent?.action ?: ACTION_SYNC) {
            ACTION_SYNC -> settle(
                previous = current,
                current = repository.syncNow(rescheduleIfRunning = false),
                allowCompletionNotification = true
            )
            ACTION_RESTORE -> settle(
                previous = current,
                current = repository.syncNow(rescheduleIfRunning = true),
                allowCompletionNotification = false
            )
            ACTION_RESCHEDULE -> settle(
                previous = current,
                current = repository.syncNow(rescheduleIfRunning = true),
                allowCompletionNotification = false
            )
            ACTION_EXTEND -> {
                repository.extend()
                settle(
                    previous = current,
                    current = repository.state.value,
                    allowCompletionNotification = true
                )
            }
            ACTION_ABORT -> {
                repository.abort()
                settle(
                    previous = current,
                    current = repository.state.value,
                    allowCompletionNotification = false
                )
            }
            ACTION_ALARM -> intent?.let { handleAlarm(it, current) }
        }
        return START_STICKY
    }

    private fun handleAlarm(intent: Intent, previous: SessionState) {
        val afterSync = repository.syncNow(rescheduleIfRunning = false)
        if (afterSync !is SessionState.Running) {
            settle(previous, afterSync, allowCompletionNotification = true)
            return
        }

        val target = intent.getStringExtra(SessionAlarms.EXTRA_TARGET)
        val atElapsedMs = intent.getLongExtra(SessionAlarms.EXTRA_AT_ELAPSED_MS, -1L)
        val kind = SessionAlarms.kindFromName(intent.getStringExtra(SessionAlarms.EXTRA_KIND))
        val minutes = intent.getIntExtra(SessionAlarms.EXTRA_MINUTES, -1)

        if (target == SessionAlarms.TARGET_MILESTONE &&
            kind != null &&
            minutes > 0 &&
            atElapsedMs > 0L &&
            repository.isMilestoneScheduled(afterSync.session, atElapsedMs, kind, minutes)
        ) {
            haptics.milestone(kind)
            SessionNotifications.milestone(
                context = this,
                session = afterSync.session,
                kind = kind,
                minutes = minutes,
                remainingMs = afterSync.session.remainingMs(SystemClock.elapsedRealtime())
            )
        }

        repository.rescheduleNow(
            notBeforeElapsedMs = if (target == SessionAlarms.TARGET_MILESTONE) atElapsedMs else null
        )
        updateOngoing(afterSync.session)
    }

    private fun settle(
        previous: SessionState,
        current: SessionState,
        allowCompletionNotification: Boolean
    ) {
        if (current is SessionState.Running) {
            updateOngoing(current.session)
            return
        }
        if (current is SessionState.Completed &&
            allowCompletionNotification &&
            previous !is SessionState.Completed
        ) {
            SessionNotifications.completion(this, current.session)
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun updateOngoing(session: com.ebiscott.anchor.domain.ActiveSession) {
        val notification = SessionNotifications.ongoing(
            this,
            session,
            session.remainingMs(SystemClock.elapsedRealtime())
        )
        getSystemService(android.app.NotificationManager::class.java)
            .notify(SessionNotifications.ONGOING_ID, notification)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_SYNC = "com.ebiscott.anchor.action.SYNC_SESSION"
        const val ACTION_RESTORE = "com.ebiscott.anchor.action.RESTORE_SESSION"
        const val ACTION_RESCHEDULE = "com.ebiscott.anchor.action.RESCHEDULE_ALARMS"
        const val ACTION_EXTEND = "com.ebiscott.anchor.action.EXTEND_SESSION"
        const val ACTION_ABORT = "com.ebiscott.anchor.action.ABORT_SESSION"
        const val ACTION_ALARM = "com.ebiscott.anchor.action.DELIVER_SESSION_ALARM"

        fun sync(context: Context) {
            context.startForegroundService(serviceIntent(context, ACTION_SYNC))
        }

        fun startSession(
            context: Context,
            label: String,
            intention: String,
            plannedMinutes: Int
        ): Boolean {
            val started = SessionRepository.get(context).startSession(
                label = label,
                intention = intention,
                plannedMs = plannedMinutes * 60_000L
            ) ?: return false
            sync(context)
            return true
        }

        fun extendSession(context: Context): Boolean {
            val extended = SessionRepository.get(context).extend()
            if (extended) sync(context)
            return extended
        }

        private fun serviceIntent(context: Context, action: String): Intent =
            Intent(context, SessionService::class.java).setAction(action)
    }
}
