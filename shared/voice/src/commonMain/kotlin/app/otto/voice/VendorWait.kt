package app.otto.voice

const val WARM_UP_TIMEOUT_MS = 10_000L
const val SPEECH_TO_TEXT_SET_UP_TIMEOUT_MS = 3_000L
const val SPEECH_TO_TEXT_FINAL_TIMEOUT_MS = 3_000L
const val SPEECH_TO_TEXT_NO_INTERIM_TIMEOUT_MS = 1_500L
const val MODEL_FIRST_TOKEN_TIMEOUT_MS = 8_000L
const val MODEL_NEXT_TOKEN_TIMEOUT_MS = 8_000L
const val TOOL_TIMEOUT_MS = 10_000L
const val CONSULT_TIMEOUT_MS = 58_000L
const val TEXT_TO_SPEECH_FIRST_AUDIO_TIMEOUT_MS = 3_000L
const val TEXT_TO_SPEECH_NEXT_AUDIO_TIMEOUT_MS = 3_000L

enum class VendorWait(val wire: String, val limitMs: Long) {
    WarmUp("warm_up", WARM_UP_TIMEOUT_MS),
    SpeechToTextSetUp("stt_set_up", SPEECH_TO_TEXT_SET_UP_TIMEOUT_MS),
    SpeechToTextFinal("stt_final", SPEECH_TO_TEXT_FINAL_TIMEOUT_MS),
    SpeechToTextNoInterim("stt_no_interim", SPEECH_TO_TEXT_NO_INTERIM_TIMEOUT_MS),
    ModelFirstToken("model_first_token", MODEL_FIRST_TOKEN_TIMEOUT_MS),
    ModelNextToken("model_next_token", MODEL_NEXT_TOKEN_TIMEOUT_MS),
    Tool("tool", TOOL_TIMEOUT_MS),
    Consult("consult", CONSULT_TIMEOUT_MS),
    TextToSpeechFirstAudio("tts_first_audio", TEXT_TO_SPEECH_FIRST_AUDIO_TIMEOUT_MS),
    TextToSpeechNextAudio("tts_next_audio", TEXT_TO_SPEECH_NEXT_AUDIO_TIMEOUT_MS),
}
