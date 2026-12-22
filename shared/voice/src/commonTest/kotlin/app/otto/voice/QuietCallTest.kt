package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class QuietCallTest {
    private val talk = RecordedTalk()

    private fun TestScope.parts(first: AudioMode) = OttoCallParts(this, first, talkLedger = talk)

    private suspend fun TestScope.hungUpAfter(parts: OttoCallParts, during: suspend OttoCall.() -> Unit = {}): Duration? {
        val calling = launch { parts.call.run() }
        parts.call.during()
        delay(1.hours)
        val hungUp = calling.isCompleted
        calling.cancelAndJoin()
        return parts.call.length().takeIf { hungUp }
    }

    private fun assertAbout(expected: Duration, actual: Duration?) =
        assertTrue(actual != null && actual in expected..expected + 5.seconds, "expected about $expected but was $actual")

    private fun OttoCallParts.saidLast(lines: Int) = call.transcript.value.takeLast(lines).map { it.text.removePrefix("Otto says ").substringBefore('_') }

    @Test
    fun aMutedCallLeftQuietAsksStillThereAndThenHangsUp() = runTest {
        val parts = parts(AudioMode.Speaker)
        val length = hungUpAfter(parts) {
            delay(5.seconds)
            mute(true)
        }
        assertAbout(5.minutes + 5.seconds, length)
        assertEquals(listOf("stillthere", "idlegoodbye"), parts.saidLast(2))
    }

    @Test
    fun aTypedOnlyCallLeftQuietAsksStillThereInTextAloneAndThenHangsUp() = runTest {
        val parts = parts(AudioMode.ChatOnly)
        assertAbout(5.minutes, hungUpAfter(parts))
        assertEquals(listOf("stillthere", "idlegoodbye"), parts.saidLast(2))
        assertEquals(emptyList(), parts.speaker.played)
    }

    @Test
    fun aTypedMessageKeepsATypedOnlyCallOpen() = runTest {
        val length = hungUpAfter(parts(AudioMode.ChatOnly)) {
            delay(3.minutes)
            type("Any codes?")
            delay(4.minutes + 30.seconds)
            type("Is it safe to drive?")
        }
        assertAbout(12.minutes + 30.seconds, length)
    }

    @Test
    fun aTypedOnlyCallWrapsUpAtTheFirstQuietMomentAfterFifteenMinutes() = runTest {
        val parts = parts(AudioMode.ChatOnly)
        val length = hungUpAfter(parts) {
            repeat(10) {
                delay(2.minutes)
                type("And now?")
            }
        }
        assertAbout(15.minutes, length)
        assertEquals(listOf("wrapup"), parts.saidLast(1))
    }

    @Test
    fun unmutingStartsTheQuietCountAgainAtTheLimitForAnOpenMic() = runTest {
        val length = hungUpAfter(parts(AudioMode.Speaker)) {
            mute(true)
            delay(3.minutes + 50.seconds)
            mute(false)
        }
        assertAbout(4.minutes + 50.seconds, length)
    }

    @Test
    fun aCallOnHoldNeverHangsUp() = runTest {
        val parts = parts(AudioMode.Speaker)
        val length = hungUpAfter(parts) {
            delay(5.seconds)
            parts.holds.value = CallHold.Held(HoldCause.Loss)
        }
        assertNull(length)
    }

    @Test
    fun ottosVoiceIsTalkWhileTheUserIsMuted() = runTest {
        hungUpAfter(parts(AudioMode.Speaker)) { mute(true) }
        val pickupFollowUpAndStillThere = 800.milliseconds + 500.milliseconds + 800.milliseconds
        assertAbout(pickupFollowUpAndStillThere, talk.reports.lastOrNull()?.second)
    }
}
