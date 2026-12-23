package app.otto.voice

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

internal suspend fun SpeechOut.finishSaying(talk: OttoTalk?) {
    talk?.join()
    finishPlaying()
    withTimeoutOrNull(PLAYING_AT_MOST) { while (playing) delay(PLAYING_CHECK_EVERY) }
}

private val PLAYING_CHECK_EVERY = 50.milliseconds
private val PLAYING_AT_MOST = 2.seconds
