package app.otto.voice

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

fun TextToSpeech.speak(sentence: String, tone: Tone): Flow<ReplyAudio> =
    speak(flowOf(SpeechPiece.Words(sentence), SpeechPiece.SentenceEnd), tone).filterIsInstance<SpeechSound.Audio>().map { it.audio }

fun List<SpeechPiece>.sentences(): List<String> {
    val sentences = mutableListOf("")
    forEach { piece ->
        when (piece) {
            is SpeechPiece.Words -> sentences[sentences.lastIndex] += piece.text
            SpeechPiece.SentenceEnd -> sentences += ""
        }
    }
    return sentences.filter { it.isNotEmpty() }
}
