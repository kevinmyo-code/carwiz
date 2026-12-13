package app.otto.voice

import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AudioEffect
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor

internal enum class MicEffect(val wire: String, val turnOn: Boolean, val available: () -> Boolean, val create: (audioSession: Int) -> AudioEffect?) {
    EchoCanceling("aec", turnOn = true, AcousticEchoCanceler::isAvailable, AcousticEchoCanceler::create),
    NoiseSuppression("ns", turnOn = true, NoiseSuppressor::isAvailable, NoiseSuppressor::create),
    GainControl("agc", turnOn = false, AutomaticGainControl::isAvailable, AutomaticGainControl::create),
}

internal class MicEffects private constructor(private val attached: List<AudioEffect>) {
    fun release() = attached.forEach(AudioEffect::release)

    companion object {
        fun attach(
            audioSession: Int,
            log: VoiceLog,
            create: (MicEffect, audioSession: Int) -> AudioEffect? = { effect, session -> effect.create(session) },
        ): MicEffects {
            val attached = mutableListOf<AudioEffect>()
            val states = MicEffect.entries.map { effect ->
                val state = if (!effect.available()) "unavailable" else create(effect, audioSession)?.also(attached::add)?.turnedOnIfWanted(effect) ?: "failed"
                "${effect.wire}=$state"
            }
            log.write("mic_effects ${states.joinToString(" ")}")
            return MicEffects(attached)
        }

        private fun AudioEffect.turnedOnIfWanted(effect: MicEffect): String {
            if (!effect.turnOn) return wire(enabled)
            val was = enabled
            setEnabled(true)
            return "${wire(enabled)}(was=${wire(was)})"
        }

        private fun wire(on: Boolean) = if (on) "on" else "off"
    }
}
