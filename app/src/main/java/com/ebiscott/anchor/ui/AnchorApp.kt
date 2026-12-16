package com.ebiscott.anchor.ui

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.ebiscott.anchor.domain.SessionState
import com.ebiscott.anchor.domain.TimerPreset
import com.ebiscott.anchor.domain.TimerState
import com.ebiscott.anchor.platform.Haptics
import com.ebiscott.anchor.platform.SessionRepository
import com.ebiscott.anchor.platform.SessionService
import com.ebiscott.anchor.ui.session.DoneScreen
import com.ebiscott.anchor.ui.session.SessionScreen
import com.ebiscott.anchor.ui.timer.CountdownScreen
import com.ebiscott.anchor.ui.timer.TimerScreen

@Composable
fun AnchorApp(
    resumeTick: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = remember { Haptics(context) }
    val repository = remember { SessionRepository.get(context) }
    val sessionState by repository.state.collectAsState()
    val alarmManager = remember { context.getSystemService(AlarmManager::class.java) }

    var countingDown by rememberSaveable { mutableStateOf(false) }
    var presetName by rememberSaveable { mutableStateOf(TimerPreset.FORTY_FIVE.name) }
    var minutes by rememberSaveable { mutableStateOf(TimerPreset.FORTY_FIVE.defaultMinutes) }
    var sessionMinutes by rememberSaveable { mutableStateOf(TimerPreset.FORTY_FIVE.defaultMinutes) }

    val exactAlarmReady = remember(resumeTick) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
    }
    var notificationsReady by remember(resumeTick) {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsReady = granted
    }

    val preset = TimerPreset.valueOf(presetName)
    val timerState = TimerState.of(preset, minutes)
    val isDark = sessionState is SessionState.Running

    SideEffect {
        val window = context.findActivity()?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark
    }

    Box(modifier = modifier.fillMaxSize()) {
        when (val current = sessionState) {
            is SessionState.Running -> SessionScreen(
                session = current.session,
                config = repository.config,
                haptics = haptics,
                onExtend = { SessionService.extendSession(context) }
            )
            is SessionState.Completed -> DoneScreen(
                session = current.session,
                minutesToday = repository.minutesToday(),
                haptics = haptics,
                onConfirm = {
                    haptics.click()
                    repository.acknowledgeDone()
                }
            )
            else -> if (countingDown) {
                CountdownScreen(
                    haptics = haptics,
                    onFinished = {
                        countingDown = false
                        SessionService.startSession(
                            context = context,
                            label = "Focus",
                            intention = "",
                            plannedMinutes = sessionMinutes
                        )
                    }
                )
            } else {
                TimerScreen(
                    state = timerState,
                    haptics = haptics,
                    onSelectPreset = { newPreset ->
                        presetName = newPreset.name
                        minutes = newPreset.defaultMinutes
                    },
                    onMinutesChange = { value ->
                        minutes = value.coerceIn(TimerState.MIN_MINUTES, preset.maxMinutes)
                    },
                    onStart = {
                        sessionMinutes = timerState.minutes
                        countingDown = true
                    },
                    showExactAlarmWarning = !exactAlarmReady,
                    onEnableExactAlarms = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val intent = Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:${context.packageName}")
                            )
                            runCatching { context.startActivity(intent) }
                        }
                    },
                    showNotificationWarning = !notificationsReady,
                    onEnableNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(
                                Manifest.permission.POST_NOTIFICATIONS
                            )
                        }
                    }
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
