package com.autoquizdz.app.ui.simulator

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin

/**
 * Tiny synthesized sound set for the simulator (no audio assets or libraries needed):
 * a two-tone car horn (loops while held) and the indicator relay "tick / tock".
 * Every call is defensive: audio problems must never break the driving screen.
 */
class SimSound {
    private val rate = 22050
    private var horn: AudioTrack? = null
    private var tick: AudioTrack? = null
    private var tock: AudioTrack? = null
    private var hornPlaying = false
    var enabled = true
        set(v) { field = v; if (!v) setHorn(false) }

    init {
        runCatching {
            // horn: 0.5 s loop of 400 Hz + 500 Hz (major third, typical European dual horn) with soft clipping
            val n = rate / 2
            val buf = ShortArray(n) { i ->
                val t = i.toDouble() / rate
                val s = 0.55 * sin(2 * PI * 400 * t) + 0.45 * sin(2 * PI * 500 * t) + 0.18 * sin(2 * PI * 1200 * t)
                (kotlin.math.tanh(s * 1.6) * 0.55 * Short.MAX_VALUE).toInt().toShort()
            }
            horn = staticTrack(buf).apply { setLoopPoints(0, n, -1) }
            tick = staticTrack(click(1800.0))
            tock = staticTrack(click(1300.0))
        }
    }

    private fun click(freq: Double): ShortArray {
        val n = rate / 40
        return ShortArray(n) { i ->
            val t = i.toDouble() / rate
            val env = kotlin.math.exp(-t * 180)
            (sin(2 * PI * freq * t) * env * 0.45 * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun staticTrack(data: ShortArray): AudioTrack {
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(data.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(data, 0, data.size)
        return track
    }

    fun setHorn(on: Boolean) {
        if (on == hornPlaying) return
        hornPlaying = on
        runCatching {
            val h = horn ?: return
            if (on && enabled) { h.stop(); h.reloadStaticData(); h.setLoopPoints(0, rate / 2, -1); h.play() } else h.pause()
        }
    }

    /** Indicator relay: call on each blink edge. */
    fun relay(on: Boolean) {
        if (!enabled) return
        runCatching {
            val t = (if (on) tick else tock) ?: return
            t.stop(); t.reloadStaticData(); t.play()
        }
    }

    fun release() {
        runCatching { horn?.release(); tick?.release(); tock?.release() }
        horn = null; tick = null; tock = null
    }
}
