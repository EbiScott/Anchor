package com.ebiscott.anchor.domain

import kotlin.math.roundToInt

enum class TimerPreset(
    val label: String,
    val maxMinutes: Int,
    val defaultMinutes: Int
) {
    FIFTEEN("15 min", 15, 15),
    FORTY_FIVE("45 min", 45, 45),
    THREE_HOURS("3 hours", 180, 180),
    CUSTOM("Custom", 720, 60)
}

class TimerState private constructor(
    val preset: TimerPreset,
    val minutes: Int
) {
    val maxMinutes: Int get() = preset.maxMinutes
    val clockText: String get() = formatClock(minutes)
    val bezelFraction: Float get() = minutes.toFloat() / maxMinutes

    fun selectPreset(preset: TimerPreset): TimerState =
        TimerState(preset, preset.defaultMinutes)

    fun withMinutes(value: Int): TimerState =
        TimerState(preset, value.coerceIn(MIN_MINUTES, maxMinutes))

    fun increment(): TimerState = withMinutes(minutes + 1)

    fun decrement(): TimerState = withMinutes(minutes - 1)

    fun withBezelFraction(fraction: Float): TimerState {
        val value = (fraction.coerceIn(0f, 1f) * maxMinutes).roundToInt()
        return withMinutes(value)
    }

    companion object {
        const val MIN_MINUTES = 1

        fun forPreset(preset: TimerPreset = TimerPreset.FORTY_FIVE): TimerState =
            TimerState(preset, preset.defaultMinutes)

        fun of(preset: TimerPreset, minutes: Int): TimerState =
            TimerState(preset, minutes.coerceIn(MIN_MINUTES, preset.maxMinutes))
    }
}

fun formatClock(minutes: Int): String {
    val safeMinutes = minutes.coerceAtLeast(0)
    val hours = safeMinutes / 60
    val remainder = safeMinutes % 60
    return hours.toString().padStart(2, '0') + ":" + remainder.toString().padStart(2, '0')
}

object HeatScale {
    private val stops = listOf(
        HeatStop(15, 0xFF4F4947.toInt()),
        HeatStop(40, 0xFF7B4B32.toInt()),
        HeatStop(80, 0xFFB34A24.toInt()),
        HeatStop(180, 0xFFF4551A.toInt())
    )

    fun argbFor(minutes: Int): Int {
        val value = minutes.coerceAtLeast(stops.first().minutes)
        if (value >= stops.last().minutes) return stops.last().argb

        for (index in 1 until stops.size) {
            val upper = stops[index]
            if (value <= upper.minutes) {
                val lower = stops[index - 1]
                val span = (upper.minutes - lower.minutes).toFloat()
                val fraction = if (span == 0f) 0f else (value - lower.minutes) / span
                return interpolate(lower.argb, upper.argb, fraction)
            }
        }
        return stops.last().argb
    }

    private data class HeatStop(val minutes: Int, val argb: Int)

    private fun interpolate(from: Int, to: Int, fraction: Float): Int {
        val alpha = lerp((from ushr 24) and 0xFF, (to ushr 24) and 0xFF, fraction)
        val red = lerp((from ushr 16) and 0xFF, (to ushr 16) and 0xFF, fraction)
        val green = lerp((from ushr 8) and 0xFF, (to ushr 8) and 0xFF, fraction)
        val blue = lerp(from and 0xFF, to and 0xFF, fraction)
        return (alpha shl 24) or (red shl 16) or (green shl 8) or blue
    }

    private fun lerp(start: Int, end: Int, fraction: Float): Int =
        (start + (end - start) * fraction).roundToInt()
}
