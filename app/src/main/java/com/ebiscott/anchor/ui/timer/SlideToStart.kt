package com.ebiscott.anchor.ui.timer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ebiscott.anchor.platform.Haptics
import com.ebiscott.anchor.ui.theme.AnchorColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SlideToStart(
    onStart: () -> Unit,
    haptics: Haptics,
    modifier: Modifier = Modifier
) {
    val currentOnStart by rememberUpdatedState(onStart)
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var widthPx by remember { mutableIntStateOf(0) }

    val handleSize = 54.dp
    val edgePadding = 4.dp
    val handleSizePx = with(density) { handleSize.toPx() }
    val edgePaddingPx = with(density) { edgePadding.toPx() }
    val maxOffset = (widthPx - handleSizePx - edgePaddingPx * 2f).coerceAtLeast(1f)
    val threshold = 0.82f
    val fillFraction = if (widthPx == 0) {
        0f
    } else {
        ((edgePaddingPx + handleSizePx / 2f + progress.value * maxOffset) / widthPx)
            .coerceIn(0f, 1f)
    }

    Box(
        modifier = modifier
            .height(62.dp)
            .onSizeChanged { widthPx = it.width }
            .clip(RoundedCornerShape(31.dp))
            .background(AnchorColors.Surface)
            .pointerInput(maxOffset, threshold) {
                var localFraction = 0f
                var armed = false
                detectHorizontalDragGestures(
                    onDragStart = {
                        localFraction = progress.value
                        armed = localFraction >= threshold
                    },
                    onDragEnd = {
                        if (localFraction >= threshold) {
                            haptics.click()
                            currentOnStart()
                            scope.launch { progress.snapTo(0f) }
                        } else {
                            scope.launch {
                                progress.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(dampingRatio = 0.75f, stiffness = 300f)
                                )
                            }
                        }
                        armed = false
                    },
                    onDragCancel = {
                        armed = false
                        scope.launch {
                            progress.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.75f, stiffness = 300f)
                            )
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        localFraction = (localFraction + dragAmount / maxOffset).coerceIn(0f, 1f)
                        scope.launch { progress.snapTo(localFraction) }
                        val crossed = localFraction >= threshold
                        if (crossed && !armed) {
                            haptics.click()
                            armed = true
                        } else if (!crossed && armed) {
                            haptics.tick()
                            armed = false
                        }
                    }
                )
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fillFraction)
                .background(AnchorColors.Accent.copy(alpha = 0.16f))
        )
        Text(
            text = "SLIDE TO START",
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer { alpha = (1f - progress.value * 1.4f).coerceIn(0f, 1f) },
            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.5.sp),
            color = AnchorColors.Muted
        )
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (edgePaddingPx + progress.value * maxOffset).roundToInt(),
                        y = edgePaddingPx.roundToInt()
                    )
                }
                .size(handleSize)
                .clip(CircleShape)
                .background(AnchorColors.Accent),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(20.dp)) {
                val stroke = 2.4.dp.toPx()
                for (index in 0..1) {
                    val startX = size.width * (0.22f + index * 0.30f)
                    val tipX = startX + size.width * 0.20f
                    drawLine(
                        color = Color.White,
                        start = Offset(startX, size.height * 0.22f),
                        end = Offset(tipX, size.height * 0.5f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(tipX, size.height * 0.5f),
                        end = Offset(startX, size.height * 0.78f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}
