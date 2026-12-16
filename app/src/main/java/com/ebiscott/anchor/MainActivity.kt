package com.ebiscott.anchor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ebiscott.anchor.ui.BlockDigits
import com.ebiscott.anchor.ui.theme.AnchorColors
import com.ebiscott.anchor.ui.theme.AnchorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AnchorTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = AnchorColors.Background
                ) {
                    PhaseZeroScreen()
                }
            }
        }
    }
}

@Composable
private fun PhaseZeroScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BlockDigits(
            value = "00:45",
            color = AnchorColors.Ink,
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = "Anchor",
            style = MaterialTheme.typography.headlineMedium,
            color = AnchorColors.Ink
        )
        Text(
            text = "Phase 0",
            style = MaterialTheme.typography.labelLarge,
            color = AnchorColors.Muted
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun PhaseZeroPreview() {
    AnchorTheme {
        Surface(color = AnchorColors.Background) {
            PhaseZeroScreen()
        }
    }
}
