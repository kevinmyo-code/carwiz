package app.otto.voice

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.takeWhile

internal fun Flow<SpeechSound>.wholeSentencesWhile(spoken: () -> Boolean): Flow<SpeechSound> = flow {
    var inSentence = true
    emitAll(
        takeWhile { sound ->
            val goesOn = spoken() || inSentence && sound is SpeechSound.Audio
            inSentence = sound is SpeechSound.Audio
            goesOn
        },
    )
}
