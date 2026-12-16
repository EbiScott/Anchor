package com.ebiscott.anchor.ui.session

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ebiscott.anchor.domain.ActiveSession
import com.ebiscott.anchor.domain.totalDurationMs
import com.ebiscott.anchor.platform.Haptics
import com.ebiscott.anchor.ui.BlockDigits
import com.ebiscott.anchor.ui.theme.AnchorColors

@Composable
fun DoneScreen(
    session: ActiveSession,
    minutesToday: Int,
    haptics: Haptics,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val minutes = (session.totalDurationMs / 60_000L).toInt().coerceAtLeast(1)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AnchorColors.Background)
            .systemBarsPadding()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(0.35f))
        Text(
            text = "SESSION COMPLETE",
            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
            color = AnchorColors.Muted
        )
        Spacer(Modifier.height(10.dp))
        BlockDigits(
            value = "DONE",
            color = AnchorColors.Accent,
            modifier = Modifier.fillMaxWidth().height(92.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = session.label.ifBlank { "Focus" },
            style = MaterialTheme.typography.titleMedium,
            color = AnchorColors.Ink
        )
        if (session.extensionsUsed > 0) {
            Text(
                text = "${session.extensionsUsed} extension${if (session.extensionsUsed == 1) "" else "s"} used",
                style = MaterialTheme.typography.bodySmall,
                color = AnchorColors.Muted
            )
        }
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                label = "THIS SESSION",
                value = "$minutes min",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "TODAY",
                value = "$minutesToday min",
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(AnchorColors.Accent)
                .clickable {
                    haptics.click()
                    onConfirm()
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "CONFIRM",
                color = AnchorColors.Surface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = AnchorColors.Surface
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp),
                color = AnchorColors.Muted
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = AnchorColors.Ink
            )
        }
    }
}
