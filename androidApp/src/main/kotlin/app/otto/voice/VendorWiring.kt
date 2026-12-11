package app.otto.voice

import app.otto.voice.demo.DemoLanguageModel
import app.otto.voice.demo.DemoSpeechToText
import app.otto.voice.demo.FixedTurnEnd
import app.otto.voice.demo.LoudnessVoiceActivity
import app.otto.voice.demo.NothingRemembered
import app.otto.voice.demo.PlaceholderClips
import app.otto.voice.demo.SilentTextToSpeech

object VendorWiring {
    fun vendors() = VoiceVendors(
        speechToText = DemoSpeechToText(),
        model = DemoLanguageModel(),
        textToSpeech = SilentTextToSpeech(),
        voiceActivity = LoudnessVoiceActivity(),
        turnEndModel = FixedTurnEnd(),
        clips = PlaceholderClips,
    )

    val clipSounds: ClipSounds = PlaceholderClips

    val memory: Memory = NothingRemembered
}
