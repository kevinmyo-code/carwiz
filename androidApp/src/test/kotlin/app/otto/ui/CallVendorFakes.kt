package app.otto.ui

import app.otto.voice.AccountRefused
import app.otto.voice.AccountStop
import app.otto.voice.AudioWindow
import app.otto.voice.CarSnapshot
import app.otto.voice.Clip
import app.otto.voice.ClipPicker
import app.otto.voice.LanguageModel
import app.otto.voice.Memory
import app.otto.voice.ModelEvent
import app.otto.voice.ModelRequest
import app.otto.voice.Recall
import app.otto.voice.ReplyAudio
import app.otto.voice.SpeechPiece
import app.otto.voice.SpeechSound
import app.otto.voice.SpeechToText
import app.otto.voice.SpeechToTextStep
import app.otto.voice.TextToSpeech
import app.otto.voice.Tone
import app.otto.voice.VoiceVendors
import kotlin.random.Random
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

fun fakeVendors(model: LanguageModel = ReadsTheCodes()) = VoiceVendors(
    speechToText = HeardNothing(),
    model = model,
    textToSpeech = SilentVoice(),
    voiceActivity = { 0f },
    turnEndModel = { 0f },
    consultant = { error("this test runs no consult") },
    feedback = { error("this test sends no feedback") },
)

fun oneClipEach() = ClipPicker({ kind -> listOf(Clip("${kind.name.lowercase()}_1", "${kind.name} clip")) }, Random(1))

val rememberNothing = Memory { Recall.Known.Nothing }

private class HeardNothing : SpeechToText {
    override val heardSoFar: Flow<String> = emptyFlow()

    override suspend fun warmUp() = Unit

    override suspend fun awaitSetUp() = Unit

    override fun send(window: AudioWindow) = Unit

    override suspend fun finishTurn(soFar: (String) -> Unit, steps: (SpeechToTextStep) -> Unit) = ""

    override fun close() = Unit
}

private class ReadsTheCodes : LanguageModel {
    override suspend fun warmUp() = Unit

    override fun stream(request: ModelRequest): Flow<ModelEvent> {
        val car = request.car as CarSnapshot.Scanned
        return flowOf(ModelEvent.Text("The ${car.car} has ${car.codes.orEmpty().joinToString { it.code }}."))
    }
}

class RefusedAccount(private val stop: AccountStop) : LanguageModel {
    override suspend fun warmUp() = Unit

    override fun stream(request: ModelRequest): Flow<ModelEvent> = flow { throw AccountRefused(stop, IllegalStateException("refused")) }
}

private class SilentVoice : TextToSpeech {
    override suspend fun warmUp() = Unit

    override fun speak(run: Flow<SpeechPiece>, tone: Tone): Flow<SpeechSound> = run.map { if (it is SpeechPiece.Words) SpeechSound.Audio(ReplyAudio(ShortArray(0))) else SpeechSound.SentenceEnd }

    override fun close() = Unit
}
