package com.genesisbjj.timer

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/** Sons gerados no proprio app; o volume segue o volume de midia do aparelho. */
/** Frequencia (Hz), intensidade e velocidade de queda de cada parcial do sino. */
private val PARTIALS = listOf(
    Triple(540.0, 0.6, 1.6),
    Triple(1085.0, 1.0, 2.0),
    Triple(1460.0, 0.7, 2.6),
    Triple(2190.0, 0.5, 3.4),
    Triple(2980.0, 0.35, 4.5),
    Triple(4150.0, 0.2, 6.0),
)

class Buzzer(private val context: Context) {
    private val rate = 44_100
    private val handler = Handler(Looper.getMainLooper())

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    /** Cada som e gerado uma vez e reaproveitado. */
    private val sounds = mutableMapOf<Signal, ShortArray>()

    private fun create(signal: Signal): ShortArray = when (signal) {
        Signal.COUNT, Signal.FIGHT_START -> error("$signal usa arquivo em res/raw")
        // Gongo sintetizado: tres toques no fim do round.
        Signal.FIGHT_END -> bell(strikes = 3, gapMs = 280, tailMs = 2000)
        Signal.WARNING -> beeps(1500.0, 90, 3)
        // Fim do treino: duas series de tres toques.
        Signal.FINISHED -> bell(3, 280, 900) + bell(3, 280, 3000)
    }

    fun play(signal: Signal) {
        when (signal) {
            Signal.COUNT -> playFile(R.raw.contagem)
            Signal.FIGHT_START -> playFile(R.raw.inicio)
            else -> playSynth(signal)
        }
    }

    private fun playFile(id: Int) {
        val player = MediaPlayer.create(context, id, attributes, AudioManager.AUDIO_SESSION_ID_GENERATE)
            ?: return
        player.setOnCompletionListener { it.release() }
        player.start()
    }

    private fun playSynth(signal: Signal) {
        val samples = sounds.getOrPut(signal) { create(signal) }
        val track = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * 2)
            .build()
        track.write(samples, 0, samples.size)
        track.play()
        handler.postDelayed({ track.release() }, samples.size * 1000L / rate + 300)
    }

    /** Sino metalico: parciais nao harmonicas, as agudas somem antes das graves. */
    private fun bell(strikes: Int, gapMs: Int, tailMs: Int): ShortArray {
        val gap = rate * gapMs / 1000
        val tail = rate * tailMs / 1000
        val strike = DoubleArray(tail) { i ->
            val t = i.toDouble() / rate
            PARTIALS.sumOf { (hz, level, decay) -> level * exp(-t * decay) * sin(2 * PI * hz * t) }
        }
        val mix = DoubleArray(gap * (strikes - 1) + tail)
        repeat(strikes) { n -> strike.forEachIndexed { i, v -> mix[n * gap + i] += v } }
        val peak = mix.maxOf { abs(it) }
        val fade = rate / 20
        return ShortArray(mix.size) { i ->
            val end = minOf(1.0, (mix.size - i).toDouble() / fade)
            (mix[i] / peak * end * 0.95 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    /** Onda com harmonico para ser ouvida no tatame. */
    private fun tone(hz: Double, ms: Int): ShortArray {
        val total = rate * ms / 1000
        val fade = rate / 100
        return ShortArray(total) { i ->
            val t = 2 * PI * hz * i / rate
            val envelope = minOf(1.0, i.toDouble() / fade, (total - i).toDouble() / fade)
            ((sin(t) + sin(3 * t) / 3) * envelope * 0.95 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun beeps(hz: Double, ms: Int, count: Int): ShortArray {
        val beep = tone(hz, ms)
        val step = beep.size + rate / 8
        val out = ShortArray(step * count)
        repeat(count) { beep.copyInto(out, it * step) }
        return out
    }
}
