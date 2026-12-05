package com.genesisbjj.timer

import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

class MainActivity : ComponentActivity() {
    private val viewModel: TimerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        volumeControlStream = AudioManager.STREAM_MUSIC
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF2F7BD0),
                    onPrimary = Color.White,
                    background = Color.Black,
                    surface = Color.Black,
                )
            ) {
                Surface(Modifier.fillMaxSize()) {
                    val state = viewModel.state
                    val modifier = Modifier.safeDrawingPadding()
                    if (state == null) {
                        SetupScreen(viewModel.config, viewModel::start, modifier)
                    } else {
                        TimerScreen(
                            state = state,
                            totalRounds = viewModel.config.rounds,
                            warning = viewModel.config.warning,
                            onTogglePause = viewModel::togglePause,
                            onRestart = viewModel::restart,
                            onEnd = viewModel::end,
                            modifier = modifier,
                        )
                    }
                }
            }
        }
    }
}
