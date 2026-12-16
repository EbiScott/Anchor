package com.ebiscott.anchor.ui.session

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ebiscott.anchor.domain.ActiveSession
import com.ebiscott.anchor.domain.SessionConfig
import com.ebiscott.anchor.domain.formatClock
import com.ebiscott.anchor.domain.remainingMs
import com.ebiscott.anchor.platform.Haptics
import com.ebiscott.anchor.ui.BlockDigits
import com.ebiscott.anchor.ui.theme.AnchorColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

@Composable
fun SessionScreen(
    session: ActiveSession,
    config: SessionConfig,
    haptics: Haptics,
    onExtend: () -> Unit,
    modifier: Modifier = Modifier
) {
    var remainingMs by remember(session.id, session.endsAtElapsedMs) {
        mutableLongStateOf(session.remainingMs(SystemClock.elapsedRealtime()))
    }

    LaunchedEffect(session.id, session.endsAtElapsedMs) {
        while (true) {
            val remaining = session.remainingMs(SystemClock.elapsedRealtime())
            remainingMs = remaining
            if (remaining <= 0L) break
            delay(minOf(250L, remaining.coerceAtLeast(16L)))
        }
    }

    val remainingMinutes = ((remainingMs + 59_999L) / 60_000L).toInt()
    val remainingSeconds = ((remainingMs / 1_000L) % 60L).toInt()
    val remainingExtensions = (config.maxExtensions - session.extensionsUsed).coerceAtLeast(0)
    val canExtend = remainingExtensions > 0 && remainingMs > 0L
    val endWallMs = System.currentTimeMillis() + remainingMs
    val endTime = remember(endWallMs) {
        DateTimeFormatter.ofPattern("HH:mm")
            .format(Instant.ofEpochMilli(endWallMs).atZone(ZoneId.systemDefault()).toLocalTime())
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AnchorColors.Black)
            .systemBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = session.label.ifBlank { "Focus" },
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                if (session.intention.isNotBlank()) {
                    Text(
                        text = session.intention,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                }
            }
            Text(
                text = "FOCUS SESSION",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
                color = AnchorColors.Accent
            )
        }

        Spacer(Modifier.height(16.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = AnchorColors.Night
        ) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 18.dp)) {
                Text(
                    text = "REMAINING",
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
                    color = Color.White.copy(alpha = 0.55f)
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BlockDigits(
                        value = formatClock(remainingMinutes),
                        color = Color(0xFFF2ECE8),
                        modifier = Modifier.weight(1f).height(108.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(
                        modifier = Modifier.width(58.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "SEC",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp),
                            color = Color.White.copy(alpha = 0.5f)
                        )
                        Spacer(Modifier.height(4.dp))
                        BlockDigits(
                            value = remainingSeconds.toString().padStart(2, '0'),
                            color = AnchorColors.Accent,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(AnchorColors.Night)
                    .clickable(enabled = canExtend) {
                        haptics.click()
                        onExtend()
                    }
                    .padding(16.dp)
            ) {
                Column {
                    Text(
                        text = "+15 MIN",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (canExtend) Color.White else Color.White.copy(alpha = 0.35f)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(config.maxExtensions) { index ->
                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .width(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (index < remainingExtensions) AnchorColors.Accent
                                        else Color.White.copy(alpha = 0.16f)
                                    )
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (canExtend) "Tap to extend" else "Extensions used",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.45f)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(AnchorColors.Night)
                    .padding(16.dp)
            ) {
                Column {
                    Text(
                        text = "ENDS",
                        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.5.sp),
                        color = Color.White.copy(alpha = 0.5f)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = endTime,
                        color = Color(0xFFF2ECE8),
                        fontSize = 30.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${session.extensionsUsed} / ${config.maxExtensions} extensions",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.45f)
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = AnchorColors.Night
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "SLIDE TO EXIT",
                        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.5.sp),
                        color = Color.White.copy(alpha = 0.45f)
                    )
                    Text(
                        text = "Earn a parachute to leave early",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.35f)
                    )
                }
                Text(
                    text = "LOCKED",
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.sp),
                    color = Color.White.copy(alpha = 0.35f)
                )
            }
        }
    }
}
