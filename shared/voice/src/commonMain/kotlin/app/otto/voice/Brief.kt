package app.otto.voice

import app.otto.model.Units

data class Brief(val text: String, val topics: List<String>)

enum class BriefVoice { Cascade, SpeechToSpeech }

data class BriefState(val car: CarSnapshot, val adapter: AdapterSeen, val units: Units, val voice: BriefVoice = BriefVoice.Cascade)

class BriefSection(val topic: String, private val condition: (BriefState) -> Boolean, private val words: (BriefState) -> String) {
    fun applies(state: BriefState): Boolean = condition(state)

    fun text(state: BriefState): String = words(state)

    companion object {
        fun always(topic: String, text: String) = BriefSection(topic, { true }, { text })
    }
}
