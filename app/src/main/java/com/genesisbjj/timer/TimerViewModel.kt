package com.genesisbjj.timer

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Sobrevive a rotacao da tela, entao a contagem nao se perde ao virar o aparelho. */
class TimerViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("timer", Context.MODE_PRIVATE)
    private val buzzer = Buzzer(app)
    private var job: Job? = null
    private var lastTick = 0L

    var config by mutableStateOf(
        Config(
            fightSeconds = prefs.getInt("fight", 5 * 60),
            restSeconds = prefs.getInt("rest", 60),
            rounds = prefs.getInt("rounds", 5),
            warning = prefs.getBoolean("warning", true),
        )
    )
        private set

    /** null = tela de configuracao. */
    var state by mutableStateOf<TimerState?>(null)
        private set

    fun start(newConfig: Config) {
        config = newConfig
        prefs.edit()
            .putInt("fight", newConfig.fightSeconds)
            .putInt("rest", newConfig.restSeconds)
            .putInt("rounds", newConfig.rounds)
            .putBoolean("warning", newConfig.warning)
            .apply()
        state = RoundTimer.start()
        buzzer.play(Signal.COUNT)
        runLoop()
    }

    fun togglePause() {
        val current = state ?: return
        if (current.phase == Phase.FINISHED) return
        if (current.running) {
            tick() // contabiliza o tempo desde o ultimo tick antes de parar
            job?.cancel()
            state = state?.copy(running = false)
        } else {
            state = current.copy(running = true)
            // Contagem ainda no inicio (depois de REINICIAR): toca o "3".
            if (current.phase == Phase.PREPARE && current.remainingMs == RoundTimer.PREPARE_MS) {
                buzzer.play(Signal.COUNT)
            }
            runLoop()
        }
    }

    fun restart() {
        job?.cancel()
        state = state?.let { RoundTimer.restart(it, config) }
    }

    fun end() {
        job?.cancel()
        state = null
    }

    private fun runLoop() {
        job?.cancel()
        lastTick = SystemClock.elapsedRealtime()
        job = viewModelScope.launch {
            while (state?.running == true) {
                delay(50)
                tick()
            }
        }
    }

    private fun tick() {
        val current = state ?: return
        val now = SystemClock.elapsedRealtime()
        val (next, signal) = RoundTimer.advance(current, config, now - lastTick)
        lastTick = now
        state = next
        signal?.let(buzzer::play)
    }
}
