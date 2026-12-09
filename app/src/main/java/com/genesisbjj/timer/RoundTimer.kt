package com.genesisbjj.timer

const val MAX_ROUNDS = 100
const val MAX_MINUTES = 999
const val MAX_WARNING_SECONDS = 600

data class Config(
    val fightSeconds: Int = 5 * 60,
    val restSeconds: Int = 60,
    val rounds: Int = 5,
    /** Segundos antes do fim do round para avisar; 0 = sem aviso. */
    val warningSeconds: Int = 10,
)

/** PREPARE = contagem 3, 2, 1 antes do gongo. */
enum class Phase { PREPARE, FIGHT, REST, FINISHED }

data class TimerState(
    val phase: Phase,
    val round: Int,
    val remainingMs: Long,
    val running: Boolean,
) {
    /** Arredonda para cima: o relogio so mostra 00:00 quando o tempo acabou. */
    val remainingSeconds: Int get() = ((remainingMs + 999) / 1000).toInt()
}

enum class Signal { COUNT, FIGHT_START, FIGHT_END, WARNING, FINISHED }

/** Regras do timer, sem dependencia do Android para poder ser testado. */
object RoundTimer {
    const val PREPARE_MS = 3_000L

    fun start() = TimerState(Phase.PREPARE, 1, PREPARE_MS, running = true)

    /** Volta ao inicio do round ou do descanso atual, parado, mantendo o numero do round. */
    fun restart(state: TimerState, config: Config): TimerState =
        if (state.phase == Phase.REST) {
            TimerState(Phase.REST, state.round, config.restSeconds * 1000L, running = false)
        } else {
            TimerState(Phase.PREPARE, state.round, PREPARE_MS, running = false)
        }

    /** Encerra o periodo atual na hora, mantendo o timer parado ou rodando. */
    fun skip(state: TimerState, config: Config): Pair<TimerState, Signal?> {
        fun period(phase: Phase, round: Int, ms: Long) = TimerState(phase, round, ms, state.running)
        val (next, signal) = when {
            state.phase == Phase.FINISHED -> return state to null
            state.phase == Phase.PREPARE ->
                period(Phase.FIGHT, state.round, config.fightSeconds * 1000L) to Signal.FIGHT_START
            state.phase == Phase.REST ->
                period(Phase.PREPARE, state.round + 1, PREPARE_MS) to Signal.COUNT
            state.round >= config.rounds ->
                return TimerState(Phase.FINISHED, state.round, 0, running = false) to Signal.FINISHED
            config.restSeconds > 0 ->
                period(Phase.REST, state.round, config.restSeconds * 1000L) to Signal.FIGHT_END
            else -> period(Phase.PREPARE, state.round + 1, PREPARE_MS) to Signal.COUNT
        }
        return next to signal.takeIf { state.running }
    }

    fun advance(state: TimerState, config: Config, elapsedMs: Long): Pair<TimerState, Signal?> {
        if (!state.running) return state to null
        val left = state.remainingMs - elapsedMs
        if (left > 0) return state.copy(remainingMs = left) to signalAt(state, config, left)
        return when {
            state.phase == Phase.PREPARE ->
                TimerState(Phase.FIGHT, state.round, config.fightSeconds * 1000L, true) to Signal.FIGHT_START
            state.phase == Phase.REST -> nextRound(state, config) to Signal.FIGHT_START
            state.round >= config.rounds ->
                TimerState(Phase.FINISHED, state.round, 0, running = false) to Signal.FINISHED
            config.restSeconds > 0 ->
                TimerState(Phase.REST, state.round, config.restSeconds * 1000L, true) to Signal.FIGHT_END
            else -> nextRound(state, config) to Signal.FIGHT_START
        }
    }

    /** Sinais tocados no meio de um periodo, ao cruzar uma marca de tempo. */
    private fun signalAt(state: TimerState, config: Config, left: Long): Signal? {
        fun crossed(mark: Long) = state.remainingMs > mark && left <= mark
        return when (state.phase) {
            Phase.FIGHT -> Signal.WARNING.takeIf { config.warningSeconds > 0 && crossed(config.warningSeconds * 1000L) }
            Phase.PREPARE, Phase.REST ->
                Signal.COUNT.takeIf { crossed(3_000) || crossed(2_000) || crossed(1_000) }
            Phase.FINISHED -> null
        }
    }

    private fun nextRound(state: TimerState, config: Config) =
        TimerState(Phase.FIGHT, state.round + 1, config.fightSeconds * 1000L, running = true)
}
