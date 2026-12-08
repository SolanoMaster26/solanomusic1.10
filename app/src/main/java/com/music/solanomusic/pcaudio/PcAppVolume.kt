// SPDX-License-Identifier: GPL-3.0-or-later
package com.music.solanomusic.pcaudio

import com.music.solanomusic.data.listentogether.ListenTogether
import com.music.solanomusic.playback.audio.AudioBlock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The app's own level on the phone while it is in a Listen Together party.
 *
 * [com.music.solanomusic.playback.audio.PrecisionAudioSink] applies this gain right after
 * the DSP chain, so it lowers only what the phone plays. The system media volume is not
 * touched. Outside a party the gain is 1.
 */
object PcAppVolume {
    private val _level = MutableStateFlow(1f)

    /** The bar's position (0..1). */
    val level: StateFlow<Float> = _level.asStateFlow()

    fun set(value: Float) {
        _level.value = value.coerceIn(0f, 1f)
    }

    /** The gain used by the previous block, so a change is ramped instead of clicking. */
    private var lastGain = 1f

    /** Called from the audio sink thread, in place, after the DSP chain. */
    internal fun applyTo(block: AudioBlock) {
        val target = if (ListenTogether.state.value.inParty) _level.value else 1f
        val from = lastGain
        if (from == 1f && target == 1f) return
        lastGain = target
        val channels = block.channelCount
        val frames = block.frameCount
        if (channels <= 0 || frames <= 0) return
        val samples = block.samples
        val step = (target - from) / frames
        var gain = from
        var at = 0
        for (frame in 0 until frames) {
            gain += step
            for (c in 0 until channels) {
                samples[at] *= gain
                at++
            }
        }
    }
}
