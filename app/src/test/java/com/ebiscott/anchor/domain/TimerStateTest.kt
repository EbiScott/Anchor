package com.ebiscott.anchor.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerStateTest {
    @Test
    fun presetsUseExpectedRanges() {
        assertEquals(15, TimerPreset.FIFTEEN.maxMinutes)
        assertEquals(45, TimerPreset.FORTY_FIVE.maxMinutes)
        assertEquals(180, TimerPreset.THREE_HOURS.maxMinutes)
        assertEquals(720, TimerPreset.CUSTOM.maxMinutes)
    }

    @Test
    fun selectingPresetResetsToPresetDefault() {
        val state = TimerState.forPreset(TimerPreset.FIFTEEN)
            .withMinutes(7)
            .selectPreset(TimerPreset.THREE_HOURS)

        assertEquals(TimerPreset.THREE_HOURS, state.preset)
        assertEquals(180, state.minutes)
    }

    @Test
    fun minutesStayInsideSelectedRange() {
        val state = TimerState.forPreset(TimerPreset.FIFTEEN)
        assertEquals(1, state.withMinutes(0).minutes)
        assertEquals(15, state.withMinutes(99).minutes)
    }

    @Test
    fun stepButtonsClampAtRangeEnds() {
        val minimum = TimerState.of(TimerPreset.FIFTEEN, 1)
        val maximum = TimerState.of(TimerPreset.FIFTEEN, 15)

        assertEquals(1, minimum.decrement().minutes)
        assertEquals(15, maximum.increment().minutes)
    }

    @Test
    fun bezelFractionMapsBottomAndTopToRange() {
        val state = TimerState.forPreset(TimerPreset.THREE_HOURS)

        assertEquals(1, state.withBezelFraction(0f).minutes)
        assertEquals(180, state.withBezelFraction(1f).minutes)
    }

    @Test
    fun bezelFractionRoundsToNearestMinute() {
        val state = TimerState.forPreset(TimerPreset.CUSTOM)

        assertEquals(360, state.withBezelFraction(0.5f).minutes)
    }

    @Test
    fun clockTextAlwaysUsesHoursAndMinutes() {
        assertEquals("00:45", formatClock(45))
        assertEquals("03:00", formatClock(180))
        assertEquals("12:00", formatClock(720))
        assertEquals("00:01", formatClock(1))
    }

    @Test
    fun heatScaleMatchesStops() {
        assertEquals(0xFF4F4947.toInt(), HeatScale.argbFor(15))
        assertEquals(0xFF7B4B32.toInt(), HeatScale.argbFor(40))
        assertEquals(0xFFB34A24.toInt(), HeatScale.argbFor(80))
        assertEquals(0xFFF4551A.toInt(), HeatScale.argbFor(180))
    }

    @Test
    fun heatScaleClampsOutsideStops() {
        assertEquals(HeatScale.argbFor(15), HeatScale.argbFor(1))
        assertEquals(HeatScale.argbFor(180), HeatScale.argbFor(720))
    }

    @Test
    fun heatScaleInterpolatesBetweenStops() {
        val low = HeatScale.argbFor(15)
        val middle = HeatScale.argbFor(27)
        val high = HeatScale.argbFor(40)

        assertNotEquals(low, middle)
        assertNotEquals(high, middle)
        assertTrue(((middle ushr 24) and 0xFF) == 0xFF)
    }
}
