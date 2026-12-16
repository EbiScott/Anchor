package com.ebiscott.anchor.ui.timer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.ebiscott.anchor.ui.theme.AnchorColors
import kotlin.math.roundToInt

@Composable
fun TimerBezelColumn(
    minutes: Int,
    maxMinutes: Int,
    onMinutesChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ChevronButton(
            up = true,
            enabled = minutes < maxMinutes,
            onClick = { onMinutesChange(minutes + 1) }
        )
        TimerBezel(
            minutes = minutes,
            maxMinutes = maxMinutes,
            onMinutesChange = onMinutesChange,
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
        ChevronButton(
            up = false,
            enabled = minutes > 1,
            onClick = { onMinutesChange(minutes - 1) }
        )
    }
}

@Composable
private fun TimerBezel(
    minutes: Int,
    maxMinutes: Int,
    onMinutesChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnChange by rememberUpdatedState(onMinutesChange)
    var heightPx by remember { mutableIntStateOf(0) }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = AnchorColors.Surface,
        shadowElevation = 1.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { heightPx = it.height }
                .pointerInput(maxMinutes, heightPx) {
                    if (heightPx == 0) return@pointerInput
                    val topPadding = 10.dp.toPx()
                    val usableHeight = (heightPx - topPadding * 2f).coerceAtLeast(1f)
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        fun update(y: Float) {
                            val fraction = 1f - ((y - topPadding) / usableHeight).coerceIn(0f, 1f)
                            currentOnChange((fraction * maxMinutes).roundToInt())
                        }
                        update(down.position.y)
                        down.consume()
                        drag(down.id) { change ->
                            update(change.position.y)
                            change.consume()
                        }
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val topPadding = 10.dp.toPx()
                val bottomPadding = 10.dp.toPx()
                val usableHeight = (size.height - topPadding - bottomPadding).coerceAtLeast(1f)
                val tickStep = when {
                    maxMinutes <= 45 -> 1
                    maxMinutes <= 180 -> 3
                    else -> 12
                }
                val majorStep = when {
                    maxMinutes <= 15 -> 5
                    maxMinutes <= 45 -> 15
                    maxMinutes <= 180 -> 30
                    else -> 120
                }
                val minorStart = size.width * 0.32f
                val majorStart = size.width * 0.22f
                val tickEnd = size.width * 0.84f

                for (minute in 1..maxMinutes step tickStep) {
                    val y = topPadding + (1f - minute.toFloat() / maxMinutes) * usableHeight
                    val major = minute % majorStep == 0 || minute == maxMinutes
                    drawLine(
                        color = AnchorColors.Ink.copy(alpha = if (major) 0.55f else 0.20f),
                        start = Offset(if (major) majorStart else minorStart, y),
                        end = Offset(tickEnd, y),
                        strokeWidth = if (major) 1.4.dp.toPx() else 1.dp.toPx()
                    )
                }

                val markerHeight = 6.dp.toPx()
                val markerY = topPadding + (1f - minutes.toFloat() / maxMinutes) * usableHeight
                drawRoundRect(
                    color = AnchorColors.Accent,
                    topLeft = Offset(size.width * 0.12f, markerY - markerHeight / 2f),
                    size = Size(size.width * 0.76f, markerHeight),
                    cornerRadius = CornerRadius(markerHeight / 2f)
                )
            }
        }
    }
}

@Composable
private fun ChevronButton(
    up: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(AnchorColors.Surface)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(14.dp)) {
            val color = if (enabled) AnchorColors.Ink else AnchorColors.Muted.copy(alpha = 0.4f)
            val stroke = 2.dp.toPx()
            val path = Path().apply {
                if (up) {
                    moveTo(size.width * 0.15f, size.height * 0.68f)
                    lineTo(size.width * 0.5f, size.height * 0.32f)
                    lineTo(size.width * 0.85f, size.height * 0.68f)
                } else {
                    moveTo(size.width * 0.15f, size.height * 0.32f)
                    lineTo(size.width * 0.5f, size.height * 0.68f)
                    lineTo(size.width * 0.85f, size.height * 0.32f)
                }
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}
