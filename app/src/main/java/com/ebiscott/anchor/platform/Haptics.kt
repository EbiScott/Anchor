package com.ebiscott.anchor.platform

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.ebiscott.anchor.domain.MilestoneKind

class Haptics(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun tick() = vibratePredefined(VibrationEffect.EFFECT_TICK, 8L, 90)

    fun click() = vibratePredefined(VibrationEffect.EFFECT_CLICK, 18L, 160)

    fun countdown(step: Int) {
        val target = vibrator ?: return
        if (!target.hasVibrator()) return

        val duration = when (step) {
            3 -> 40L
            2 -> 60L
            1 -> 85L
            else -> 60L
        }
        val amplitude = when (step) {
            3 -> 120
            2 -> 170
            1 -> 220
            else -> 160
        }
        val effect = VibrationEffect.createOneShot(
            duration,
            if (target.hasAmplitudeControl()) amplitude else VibrationEffect.DEFAULT_AMPLITUDE
        )
        runCatching { target.vibrate(effect) }
    }

    fun milestone(kind: MilestoneKind) {
        val target = vibrator ?: return
        if (!target.hasVibrator()) return

        val timings: LongArray
        val amplitudes: IntArray
        when (kind) {
            MilestoneKind.ELAPSED -> {
                timings = longArrayOf(0L, 55L, 70L, 55L, 70L, 135L)
                amplitudes = intArrayOf(0, 150, 0, 190, 0, 240)
            }
            MilestoneKind.ENDING -> {
                timings = longArrayOf(0L, 160L, 80L, 160L)
                amplitudes = intArrayOf(0, 220, 0, 255)
            }
        }
        val effect = if (target.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(timings, amplitudes, -1)
        } else {
            VibrationEffect.createWaveform(timings, -1)
        }

        try {
            target.vibrate(effect)
        } catch (_: Exception) {
            vibratePredefined(VibrationEffect.EFFECT_CLICK, 120L, 220)
        }
    }

    private fun vibratePredefined(effectId: Int, fallbackDuration: Long, fallbackAmplitude: Int) {
        val target = vibrator ?: return
        if (!target.hasVibrator()) return

        val predefined = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { VibrationEffect.createPredefined(effectId) }.getOrNull()
        } else {
            null
        }
        val fallback = VibrationEffect.createOneShot(
            fallbackDuration,
            if (target.hasAmplitudeControl()) fallbackAmplitude else VibrationEffect.DEFAULT_AMPLITUDE
        )

        try {
            target.vibrate(predefined ?: fallback)
        } catch (_: Exception) {
            runCatching { target.vibrate(fallback) }
        }
    }
}
