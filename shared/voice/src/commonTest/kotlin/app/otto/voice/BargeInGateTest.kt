package app.otto.voice

import app.otto.voice.BargeInGate.Event
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BargeInGateTest {
    private val sustain = BargeInGate.SUSTAIN_WINDOWS
    private val loud = 25_000
    private val echo = 10_000

    private fun gate() = BargeInGate().apply { onReplyStart() }

    private fun feed(gate: BargeInGate, windows: Int, prob: Float, level: Int, playing: Boolean = true): List<Event> =
        (1..windows).mapNotNull { gate.onWindow(prob, level, playing) }

    @Test
    fun sustainedLoudSpeechOverTheReplyFires() {
        val fire = assertIs<Event.Fire>(feed(gate(), sustain, 0.95f, loud).single())
        assertEquals(BargeInGate.SUSTAIN_MS, fire.sustainMs)
        assertEquals(loud, fire.level)
    }

    @Test
    fun aConfidentMmHmFollowedBySilenceNeverFires() {
        val gate = gate()
        assertTrue(feed(gate, 6, 1.0f, loud).isEmpty())
        assertTrue(feed(gate, 60, 0.1f, 500).isEmpty())
    }

    @Test
    fun twoBackchannelsFurtherApartThanTheSpanNeverAddUp() {
        val gate = gate()
        assertTrue(feed(gate, 6, 1.0f, loud).isEmpty())
        assertTrue(feed(gate, BargeInGate.SPAN_WINDOWS - 6, 0.1f, 500).isEmpty())
        assertTrue(feed(gate, 6, 1.0f, loud).isEmpty())
    }

    @Test
    fun confidentSpeechAtEchoLevelNeverFires() {
        assertTrue(feed(gate(), 40, 0.99f, echo).isEmpty())
    }

    @Test
    fun theEchoFloorIsLearnedFromTheReply() {
        val gate = gate()
        assertEquals(BargeInGate.DEFAULT_ECHO_FLOOR, gate.echoFloor())
        feed(gate, 20, 0.3f, 4_000)
        assertEquals(4_000, gate.echoFloor())
        assertIs<Event.Fire>(feed(gate, sustain, 0.95f, 7_000).single())
    }

    @Test
    fun aJitteryStopFiresOnTheEighthQualifyingWindowInASpan() {
        val gate = gate()
        feed(gate, 20, 0.1f, 500)
        assertEquals(BargeInGate.MIN_LEVEL, gate.threshold())
        assertTrue(feed(gate, 7, 1.0f, 30_560).isEmpty())
        assertTrue(feed(gate, 2, 0.6f, 9_000).isEmpty())
        val fire = assertIs<Event.Fire>(feed(gate, 1, 1.0f, 30_560).single())
        assertEquals(30_560, fire.level)
    }

    @Test
    fun nothingFiresWhileTheReplyIsNotPlaying() {
        assertTrue(feed(gate(), 20, 0.99f, loud, playing = false).isEmpty())
    }

    @Test
    fun noSpeechAfterAFireIsASelfInterruptAndTwoTurnBargeInOff() {
        val gate = gate()
        feed(gate, sustain, 0.95f, loud)
        val verdict = feed(gate, 60, 0.05f, 300).filterIsInstance<Event.Verdict>().single()
        assertTrue(verdict.selfInterrupt)
        assertFalse(verdict.nowDisabled)

        gate.onReplyStart()
        feed(gate, sustain, 0.95f, loud)
        assertTrue(feed(gate, 60, 0.05f, 300).filterIsInstance<Event.Verdict>().single().nowDisabled)
        gate.onReplyStart()
        assertTrue(feed(gate, 20, 0.99f, loud).isEmpty())
    }

    @Test
    fun speechContinuingAfterAFireIsARealInterrupt() {
        val gate = gate()
        feed(gate, sustain, 0.95f, loud)
        assertFalse(feed(gate, 60, 0.9f, 20_000).filterIsInstance<Event.Verdict>().single().selfInterrupt)
        assertEquals(0, gate.selfInterrupts)
    }

    @Test
    fun oneFirePerReply() {
        val gate = gate()
        feed(gate, sustain, 0.95f, loud)
        feed(gate, 60, 0.9f, 20_000)
        assertNull(gate.onWindow(0.99f, loud, true))
    }

    @Test
    fun aShortLoudStopAgainstAQuietEchoFloorIsNotASelfInterrupt() {
        val gate = gate()
        feed(gate, 20, 0.1f, 0)
        assertIs<Event.Fire>(feed(gate, sustain, 1.0f, 22_914).single())
        val verdict = (feed(gate, 4, 0.9f, 15_000) + feed(gate, 60, 0.05f, 200)).filterIsInstance<Event.Verdict>().single()
        assertEquals(128, verdict.speechMsAfter)
        assertFalse(verdict.selfInterrupt)
    }

    @Test
    fun theReplyAfterABargeInDoesNotLearnTheUserStillTalking() {
        val gate = gate()
        feed(gate, 20, 0.1f, 500)
        assertIs<Event.Fire>(feed(gate, sustain, 0.99f, 29_738).single())
        feed(gate, 60, 0.9f, 20_000)
        gate.onReplyEnd()

        gate.onReplyStart()
        assertEquals(500, gate.echoFloor())
        assertTrue(feed(gate, 8, 0.7f, 9_785).isEmpty())
        assertTrue(feed(gate, 12, 0.1f, 500).isEmpty())
        assertEquals(500, gate.echoFloor())
        assertIs<Event.Fire>(feed(gate, sustain, 0.95f, 13_000).single())
    }

    @Test
    fun theGuardAfterTheUsersTurnEndsRunsOneSecondOfWindowsPlayedOrNot() {
        val gate = BargeInGate()
        gate.onUserTurnEnd()
        feed(gate, 20, 0.1f, 300, playing = false)
        gate.onReplyStart()
        feed(gate, 10, 0.7f, 9_785)
        assertEquals(BargeInGate.DEFAULT_ECHO_FLOOR, gate.echoFloor())
        feed(gate, 10, 0.1f, 500)
        assertEquals(500, gate.echoFloor())
        feed(gate, 10, 0.7f, 9_785)
        assertEquals(9_785, gate.echoFloor())
    }

    @Test
    fun aReplyTooShortToLearnKeepsThePreviousSeed() {
        val gate = gate()
        feed(gate, 20, 0.1f, 500)
        gate.onReplyEnd()
        gate.onReplyStart()
        feed(gate, BargeInGate.LEARN_WINDOWS - 1, 0.1f, 8_000)
        gate.onReplyEnd()
        gate.onReplyStart()
        assertEquals(500, gate.echoFloor())
    }

    @Test
    fun whileTheEchoCancellerWarmsUpASustainedVoiceIsIgnored() {
        val gate = gate().apply { startWarmUp() }
        val events = feed(gate, sustain * 3, 0.95f, loud)
        assertEquals(3, events.size)
        assertTrue(events.all { it is Event.Ignored })
    }

    @Test
    fun theVoiceFiresOnceTheWarmUpIsOverAndOnlyPlayedWindowsCount() {
        val gate = gate().apply { startWarmUp() }
        feed(gate, 3 * BargeInGate.WARMUP_WINDOWS, 0.1f, 500, playing = false)
        assertIs<Event.Ignored>(feed(gate, sustain, 0.95f, loud).single())
        feed(gate, BargeInGate.WARMUP_WINDOWS - sustain, 0.1f, 500)
        assertEquals(0, gate.selfInterrupts)
        assertIs<Event.Fire>(feed(gate, sustain, 0.95f, loud).single())
    }
}
