package com.ebiscott.anchor.ui.timer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ebiscott.anchor.platform.Haptics
import com.ebiscott.anchor.ui.BlockDigits
import com.ebiscott.anchor.ui.theme.AnchorColors
import kotlinx.coroutines.delay

@Composable
fun CountdownScreen(
    haptics: Haptics,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var count by remember { mutableIntStateOf(3) }
    val scale = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        for (value in 3 downTo 1) {
            count = value
            haptics.countdown(value)
            scale.snapTo(1.16f)
            scale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
            delay(280L)
        }
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AnchorColors.Background)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "FOCUS STARTS IN",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
                color = AnchorColors.Muted
            )
            Spacer(Modifier.height(24.dp))
            BlockDigits(
                value = count.toString(),
                color = AnchorColors.Accent,
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
                    .width(150.dp)
                    .height(190.dp)
            )
        }
    }
}
