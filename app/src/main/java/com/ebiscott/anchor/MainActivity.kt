package com.ebiscott.anchor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf
import com.ebiscott.anchor.domain.SessionState
import com.ebiscott.anchor.platform.SessionRepository
import com.ebiscott.anchor.platform.SessionService
import com.ebiscott.anchor.ui.AnchorApp
import com.ebiscott.anchor.ui.theme.AnchorTheme

class MainActivity : ComponentActivity() {
    private val resumeTick = mutableIntStateOf(0)
    private lateinit var repository: SessionRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = SessionRepository.get(applicationContext)
        enableEdgeToEdge()
        setContent {
            AnchorTheme {
                AnchorApp(resumeTick = resumeTick.intValue)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val wasRunning = repository.state.value is SessionState.Running
        val current = repository.syncNow(rescheduleIfRunning = false)
        if (current is SessionState.Running || wasRunning) {
            SessionService.sync(this)
        }
        resumeTick.intValue++
    }
}
