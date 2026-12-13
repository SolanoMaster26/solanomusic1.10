package com.music.solanomusic.playback.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Karaoke: turns down what is panned to the centre between [LOW_HZ] and [HIGH_HZ],
 * which is where a lead vocal normally sits. Bass, air and the sides are kept.
 *
 * This is stereo filtering, not source separation: centred instruments in the band
 * drop too, stereo reverb of the voice stays, and a mono mix loses the whole band.
 */
class KaraokeProcessor(private val enabled: () -> Boolean) {

    private var sampleRate = 0
    private var channels = 0

    /** 0 = untouched, 1 = full reduction. Ramped so the switch does not click. */
    private var amount = 0f
    private var step = 0f

    // Two cascaded Butterworth sections each way: a 4th order Linkwitz-Riley.
    private var low = arrayOf<Biquad>()
    private var high = arrayOf<Biquad>()

    /** Whether the signal is being changed right now. */
    val isActive: Boolean get() = amount > 0f

    fun configure(sampleRate: Int, channelCount: Int) {
        this.sampleRate = sampleRate
        channels = channelCount
        if (sampleRate <= 0) return
        low = Array(2) { Biquad.pass(LOW_HZ, sampleRate, highPass = false) }
        high = Array(2) { Biquad.pass(HIGH_HZ.coerceAtMost(sampleRate * 0.45), sampleRate, highPass = true) }
        step = 1f / (sampleRate * RAMP_SECONDS)
        flush()
    }

    /** Processes [frames] interleaved stereo frames in place. */
    fun process(samples: FloatArray, frames: Int) {
        if (channels != 2 || sampleRate <= 0) return
        val target = if (enabled()) 1f else 0f
        if (target == 0f && amount == 0f) return
        for (frame in 0 until frames) {
            amount = if (target > amount) minOf(target, amount + step) else maxOf(target, amount - step)
            val i = frame * 2
            val mid = (samples[i] + samples[i + 1]) * 0.5f
            val side = (samples[i] - samples[i + 1]) * 0.5f
            val kept = low[1].run(low[0].run(mid)) + high[1].run(high[0].run(mid))
            val newMid = mid + (kept - mid) * amount * STRENGTH
            samples[i] = newMid + side
            samples[i + 1] = newMid - side
        }
    }

    fun flush() {
        low.forEach { it.clear() }
        high.forEach { it.clear() }
    }

    fun reset() {
        flush()
        amount = 0f
    }

    private class Biquad(val b0: Float, val b1: Float, val b2: Float, val a1: Float, val a2: Float) {
        private var z1 = 0f
        private var z2 = 0f

        fun run(x: Float): Float {
            val y = b0 * x + z1
            z1 = b1 * x - a1 * y + z2
            z2 = b2 * x - a2 * y
            return y
        }

        fun clear() {
            z1 = 0f
            z2 = 0f
        }

        companion object {
            fun pass(hz: Double, rate: Int, highPass: Boolean): Biquad {
                val w = 2 * PI * hz / rate
                val alpha = sin(w) / sqrt(2.0)
                val c = cos(w)
                val a0 = 1 + alpha
                val edge = if (highPass) (1 + c) / 2 else (1 - c) / 2
                val middle = if (highPass) -(1 + c) else 1 - c
                return Biquad(
                    (edge / a0).toFloat(), (middle / a0).toFloat(), (edge / a0).toFloat(),
                    (-2 * c / a0).toFloat(), ((1 - alpha) / a0).toFloat(),
                )
            }
        }
    }

    companion object {
        private const val LOW_HZ = 180.0
        private const val HIGH_HZ = 7000.0
        private const val RAMP_SECONDS = 0.15f

        /** A little of the voice is left as a guide. */
        private const val STRENGTH = 0.92f
    }
}
