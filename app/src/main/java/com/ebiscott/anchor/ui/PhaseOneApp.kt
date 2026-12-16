package com.ebiscott.anchor.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.ebiscott.anchor.domain.TimerPreset
import com.ebiscott.anchor.domain.TimerState
import com.ebiscott.anchor.platform.Haptics
import com.ebiscott.anchor.ui.timer.CountdownScreen
import com.ebiscott.anchor.ui.timer.SessionPreview
import com.ebiscott.anchor.ui.timer.TimerScreen

private enum class AppStage {
    SETUP,
    COUNTDOWN,
    SESSION
}

@Composable
fun PhaseOneApp(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = remember { Haptics(context) }

    var stageName by rememberSaveable { mutableStateOf(AppStage.SETUP.name) }
    var presetName by rememberSaveable { mutableStateOf(TimerPreset.FORTY_FIVE.name) }
    var minutes by rememberSaveable { mutableStateOf(TimerPreset.FORTY_FIVE.defaultMinutes) }
    var sessionMinutes by rememberSaveable { mutableStateOf(TimerPreset.FORTY_FIVE.defaultMinutes) }

    val preset = TimerPreset.valueOf(presetName)
    val state = TimerState.of(preset, minutes)
    val stage = AppStage.valueOf(stageName)
    val isDark = stage == AppStage.SESSION

    SideEffect {
        val window = context.findActivity()?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark
    }

    Box(modifier = modifier.fillMaxSize()) {
        when (stage) {
            AppStage.SETUP -> TimerScreen(
                state = state,
                haptics = haptics,
                onSelectPreset = { newPreset ->
                    presetName = newPreset.name
                    minutes = newPreset.defaultMinutes
                },
                onMinutesChange = { value ->
                    minutes = value.coerceIn(TimerState.MIN_MINUTES, preset.maxMinutes)
                },
                onStart = {
                    sessionMinutes = state.minutes
                    stageName = AppStage.COUNTDOWN.name
                }
            )
            AppStage.COUNTDOWN -> CountdownScreen(
                haptics = haptics,
                onFinished = { stageName = AppStage.SESSION.name }
            )
            AppStage.SESSION -> SessionPreview(
                plannedMinutes = sessionMinutes,
                haptics = haptics,
                onExit = { stageName = AppStage.SETUP.name }
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
