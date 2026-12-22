package app.otto.cartesia

import app.otto.voice.OttoVoice

class SonicSpeaker(val voiceId: String, private val ownPace: Double? = null) {
    fun speed(voice: SonicVoice): Double = if (ownPace == null || voice == SonicVoice.Slower) voice.speed else ownPace

    companion object {
        const val SINGAPOREAN_VOICE = ""
        const val SINGAPOREAN_PACE = 1.0

        val ready: List<OttoVoice> = OttoVoice.entries.filter { of(it) != null }

        fun of(voice: OttoVoice): SonicSpeaker? = when (voice) {
            OttoVoice.Standard -> SonicSpeaker(SonicVoice.VOICE)
            OttoVoice.Singaporean -> inSlot(SINGAPOREAN_VOICE, SINGAPOREAN_PACE)
        }

        internal fun inSlot(voiceId: String, pace: Double): SonicSpeaker? = if (voiceId.isEmpty()) null else SonicSpeaker(voiceId, pace)
    }
}
