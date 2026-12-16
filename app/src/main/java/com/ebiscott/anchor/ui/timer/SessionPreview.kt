package com.ebiscott.anchor.ui.timer

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ebiscott.anchor.domain.formatClock
import com.ebiscott.anchor.platform.Haptics
import com.ebiscott.anchor.ui.BlockDigits
import com.ebiscott.anchor.ui.theme.AnchorColors
import kotlinx.coroutines.delay

@Composable
fun SessionPreview(
    plannedMinutes: Int,
    haptics: Haptics,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalMs = plannedMinutes * 60_000L
    val endAt = remember(plannedMinutes) { SystemClock.elapsedRealtime() + totalMs }
    var remainingMs by remember(plannedMinutes) { mutableStateOf(totalMs) }

    LaunchedEffect(endAt) {
        while (true) {
            val remaining = (endAt - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            remainingMs = remaining
            if (remaining == 0L) break
            delay(200L)
        }
    }

    val remainingMinutes = ((remainingMs + 59_999L) / 60_000L).toInt()
    val finished = remainingMs == 0L

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AnchorColors.Black)
            .systemBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FOCUS SESSION",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
                color = Color.White.copy(alpha = 0.62f)
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "${plannedMinutes} MIN",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.5.sp),
                color = AnchorColors.Accent
            )
        }
        Spacer(Modifier.weight(1f))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = AnchorColors.Night
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (finished) "DONE" else "REMAINING",
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
                    color = Color.White.copy(alpha = 0.55f)
                )
                Spacer(Modifier.height(8.dp))
                BlockDigits(
                    value = formatClock(remainingMinutes),
                    color = if (finished) AnchorColors.Accent else Color(0xFFF2ECE8),
                    modifier = Modifier.fillMaxWidth().height(112.dp)
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable {
                    haptics.click()
                    onExit()
                }
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (finished) "BACK TO TIMER" else "END PREVIEW",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.5.sp),
                color = Color.White.copy(alpha = 0.4f)
            )
        }
    }
}
