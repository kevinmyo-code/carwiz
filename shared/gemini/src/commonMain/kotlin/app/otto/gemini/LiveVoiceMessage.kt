package app.otto.gemini

import app.otto.voice.LiveEvent

sealed interface LiveVoiceMessage {
    data object SetupComplete : LiveVoiceMessage

    data class Heard(val events: List<LiveEvent>) : LiveVoiceMessage

    data object GoAway : LiveVoiceMessage

    data class Resumable(val handle: String) : LiveVoiceMessage

    data class Refused(val reason: String) : LiveVoiceMessage

    data class Unreadable(val kind: String) : LiveVoiceMessage
}
