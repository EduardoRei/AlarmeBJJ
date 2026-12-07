package com.genesisbjj.timer

import org.junit.Assert.assertEquals
import org.junit.Test

class RoundTimerTest {
    private val config = Config(fightSeconds = 60, restSeconds = 30, rounds = 2)

    private fun step(state: TimerState, ms: Long, c: Config = config) = RoundTimer.advance(state, c, ms)

    private fun firstRound(c: Config = config) = step(RoundTimer.start(), 3_000, c).first

    @Test fun countsDownBeforeFirstGong() {
        val (two, s1) = step(RoundTimer.start(), 1_000)
        assertEquals(Signal.COUNT, s1)
        val (one, s2) = step(two, 1_000)
        assertEquals(Signal.COUNT, s2)
        val (fight, s3) = step(one, 1_000)
        assertEquals(Signal.FIGHT_START, s3)
        assertEquals(TimerState(Phase.FIGHT, 1, 60_000, true), fight)
    }

    @Test fun countsDownAtEndOfRest() {
        val rest = step(firstRound(), 60_000).first
        val (three, signal) = step(rest, 27_000)
        assertEquals(Signal.COUNT, signal)
        assertEquals(null, step(three, 50).second)
    }

    @Test fun fullSessionAlternatesRoundAndRest() {
        val (rest, s1) = step(firstRound(), 60_000)
        assertEquals(Phase.REST, rest.phase)
        assertEquals(Signal.FIGHT_END, s1)
        val (second, s2) = step(rest, 30_000)
        assertEquals(2, second.round)
        assertEquals(Signal.FIGHT_START, s2)
        val (done, s3) = step(second, 60_000)
        assertEquals(Phase.FINISHED, done.phase)
        assertEquals(Signal.FINISHED, s3)
    }

    @Test fun warnsOnceAtTenSeconds() {
        val (state, signal) = step(firstRound(), 50_000)
        assertEquals(Signal.WARNING, signal)
        assertEquals(null, step(state, 50).second)
    }

    @Test fun warningCanBeDisabled() {
        val quiet = config.copy(warningSeconds = 0)
        assertEquals(null, step(firstRound(quiet), 50_000, quiet).second)
    }

    @Test fun warnsAtConfiguredSeconds() {
        val custom = config.copy(warningSeconds = 30)
        assertEquals(null, step(firstRound(custom), 29_000, custom).second)
        assertEquals(Signal.WARNING, step(firstRound(custom), 30_000, custom).second)
    }

    @Test fun restartKeepsRoundAndStops() {
        val second = step(step(firstRound(), 60_000).first, 30_000).first
        val restarted = RoundTimer.restart(step(second, 20_000).first, config)
        assertEquals(TimerState(Phase.PREPARE, 2, 3_000, false), restarted)
        assertEquals(restarted, step(restarted, 5_000).first)
    }

    @Test fun skipEndsRoundThenRest() {
        val (rest, s1) = RoundTimer.skip(firstRound(), config)
        assertEquals(TimerState(Phase.REST, 1, 30_000, true), rest)
        assertEquals(Signal.FIGHT_END, s1)
        val (prepare, s2) = RoundTimer.skip(rest, config)
        assertEquals(TimerState(Phase.PREPARE, 2, 3_000, true), prepare)
        assertEquals(Signal.COUNT, s2)
    }

    @Test fun skipWhilePausedStaysPausedAndSilent() {
        val (rest, signal) = RoundTimer.skip(firstRound().copy(running = false), config)
        assertEquals(TimerState(Phase.REST, 1, 30_000, false), rest)
        assertEquals(null, signal)
    }

    @Test fun skippingLastRoundFinishes() {
        val (done, signal) = RoundTimer.skip(firstRound().copy(round = 2), config)
        assertEquals(Phase.FINISHED, done.phase)
        assertEquals(Signal.FINISHED, signal)
    }

    @Test fun zeroRestGoesStraightToNextRound() {
        val noRest = config.copy(restSeconds = 0)
        val next = step(firstRound(noRest), 60_000, noRest).first
        assertEquals(Phase.FIGHT, next.phase)
        assertEquals(2, next.round)
    }
}
