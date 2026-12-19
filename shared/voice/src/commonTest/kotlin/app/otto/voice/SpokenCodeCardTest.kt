package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class SpokenCodeCardTest {
    @Test
    fun aCodeCardAppearsOnceTheSentenceNamingItPlaysNotWhenTheModelFinishes() = runTest {
        val reply = listOf(ModelEvent.Text("Let me look at the scan. "), ModelEvent.Text("You have one code, P0420. "))
        val parts = OttoCallParts(this, AudioMode.Speaker, rounds = listOf(reply))
        var shownAtMs = -1L
        backgroundScope.launch {
            parts.call.deck.first { it.cards.isNotEmpty() }
            shownAtMs = parts.clock.nowMs
        }
        val calling = launch { parts.call.run() }
        delay(5_000)
        parts.call.type("Any codes?")
        delay(5_000)
        calling.cancel()
        val (lookAudio, codeAudio) = parts.speaker.played.filter { it.what == "audio" }.takeLast(2)
        assertTrue(shownAtMs > lookAudio.heardAtMs, "shown at $shownAtMs, before the first sentence played at ${lookAudio.heardAtMs}: ${parts.speaker.played}")
        assertTrue(shownAtMs >= codeAudio.heardAtMs, "shown at $shownAtMs, before the code's sentence played at ${codeAudio.heardAtMs}: ${parts.speaker.played}")
    }
}
