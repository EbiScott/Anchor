package com.ebiscott.anchor.ui.timer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ebiscott.anchor.domain.HeatScale
import com.ebiscott.anchor.domain.TimerPreset
import com.ebiscott.anchor.domain.TimerState
import com.ebiscott.anchor.platform.Haptics
import com.ebiscott.anchor.ui.BlockDigits
import com.ebiscott.anchor.ui.theme.AnchorColors

@Composable
fun TimerScreen(
    state: TimerState,
    haptics: Haptics,
    onSelectPreset: (TimerPreset) -> Unit,
    onMinutesChange: (Int) -> Unit,
    onStart: () -> Unit,
    showExactAlarmWarning: Boolean = false,
    onEnableExactAlarms: () -> Unit = {},
    showNotificationWarning: Boolean = false,
    onEnableNotifications: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val applyMinutes: (Int) -> Unit = { value ->
        val clamped = value.coerceIn(TimerState.MIN_MINUTES, state.maxMinutes)
        if (clamped != state.minutes) {
            haptics.tick()
            onMinutesChange(clamped)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AnchorColors.Background)
            .systemBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        TimerHeader()
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ClockCard(state)
                PresetRow(
                    selected = state.preset,
                    onSelect = { preset ->
                        haptics.click()
                        onSelectPreset(preset)
                    }
                )
                Text(
                    text = when (state.preset) {
                        TimerPreset.CUSTOM -> "Custom range: 0:01 to 12:00"
                        else -> "Drag the ruler or use the arrows"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = AnchorColors.Muted,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                if (showExactAlarmWarning || showNotificationWarning) {
                    Spacer(Modifier.weight(1f))
                    AlertPermissionCard(
                        showExactAlarmWarning = showExactAlarmWarning,
                        onEnableExactAlarms = onEnableExactAlarms,
                        showNotificationWarning = showNotificationWarning,
                        onEnableNotifications = onEnableNotifications
                    )
                }
            }
            TimerBezelColumn(
                minutes = state.minutes,
                maxMinutes = state.maxMinutes,
                onMinutesChange = applyMinutes,
                modifier = Modifier.width(58.dp).fillMaxHeight()
            )
        }
        Spacer(Modifier.height(14.dp))
        SlideToStart(
            onStart = onStart,
            haptics = haptics,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun AlertPermissionCard(
    showExactAlarmWarning: Boolean,
    onEnableExactAlarms: () -> Unit,
    showNotificationWarning: Boolean,
    onEnableNotifications: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = AnchorColors.Surface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "SESSION ALERTS NEED ACCESS",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                color = AnchorColors.Ink,
                fontWeight = FontWeight.SemiBold
            )
            if (showExactAlarmWarning) {
                Text(
                    text = "Allow exact alarms",
                    color = AnchorColors.Accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onEnableExactAlarms() }
                        .padding(vertical = 5.dp)
                )
            }
            if (showNotificationWarning) {
                Text(
                    text = "Allow notifications",
                    color = AnchorColors.Accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onEnableNotifications() }
                        .padding(vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun ClockCard(state: TimerState) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        color = AnchorColors.Surface,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "FOCUS FOR",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
                color = AnchorColors.Muted
            )
            Spacer(Modifier.height(6.dp))
            BlockDigits(
                value = state.clockText,
                color = Color(HeatScale.argbFor(state.minutes)),
                modifier = Modifier.fillMaxWidth().height(100.dp)
            )
        }
    }
}

@Composable
private fun PresetRow(
    selected: TimerPreset,
    onSelect: (TimerPreset) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        TimerPreset.entries.forEach { preset ->
            val isSelected = preset == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (isSelected) AnchorColors.Ink else AnchorColors.Surface)
                    .clickable { onSelect(preset) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = preset.label,
                    color = if (isSelected) AnchorColors.Surface else AnchorColors.Ink,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun TimerHeader() {
    Row(
        modifier = Modifier.fillMaxWidth().height(36.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HeaderChip(text = "DAY 0")
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "ANCHOR",
                color = AnchorColors.Ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 4.sp
            )
        }
        HeaderChip(text = "0", parachute = true)
    }
}

@Composable
private fun HeaderChip(text: String, parachute: Boolean = false) {
    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(AnchorColors.Surface)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (parachute) {
            ParachuteGlyph()
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = text,
            color = AnchorColors.Ink,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
private fun ParachuteGlyph() {
    Canvas(Modifier.size(14.dp)) {
        val stroke = 1.7.dp.toPx()
        drawArc(
            color = AnchorColors.Accent,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(0f, 1f),
            size = Size(size.width, size.height * 0.58f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawLine(
            color = AnchorColors.Accent,
            start = Offset(size.width * 0.18f, size.height * 0.58f),
            end = Offset(size.width * 0.5f, size.height * 0.94f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = AnchorColors.Accent,
            start = Offset(size.width * 0.82f, size.height * 0.58f),
            end = Offset(size.width * 0.5f, size.height * 0.94f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}
