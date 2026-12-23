package app.otto.voice

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

fun TextToSpeech.speak(sentence: String, tone: Tone): Flow<ReplyAudio> =
    speak(flowOf(sentence), tone).filterIsInstance<SpeechSound.Audio>().map { it.audio }
