package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BargeInGateTest {
    private val sustain = BargeInGate.SUSTAIN_WINDOWS
    private val loud = 25_000
    private val echo = 10_000

    private fun gate() = BargeInGate().apply { onReplyStart() }

    private fun gateTurnedOff() = gate().apply {
        repeat(2) {
            assertEquals(1, fires(this, sustain, 0.95f, loud))
            onReplyResumed()
        }
        assertTrue(disabled)
    }

    private fun fires(gate: BargeInGate, windows: Int, prob: Float, level: Int, playing: Boolean = true): Int =
        (1..windows).count { gate.firesOn(prob, level, playing) }

    @Test
    fun windowsHeardInOttosEchoTailAreNotLearnedIntoTheEchoFloor() {
        val gate = gate()
        repeat(20) { gate.firesOn(0.1f, echo, playing = true) }
        repeat(20) { gate.firesOn(0.6f, loud, playing = false, inEchoTail = true) }
        repeat(20) { gate.firesOn(0.05f, 200, playing = false, inEchoTail = true) }
        assertEquals(echo, gate.echoFloor())
    }

    @Test
    fun sustainedLoudSpeechOverTheReplyFires() {
        val gate = gate()
        assertEquals(0, fires(gate, sustain - 1, 0.95f, loud))
        assertTrue(gate.firesOn(0.95f, loud, true))
    }

    @Test
    fun aConfidentMmHmFollowedBySilenceNeverFires() {
        val gate = gate()
        assertEquals(0, fires(gate, 6, 1.0f, loud))
        assertEquals(0, fires(gate, 60, 0.1f, 500))
    }

    @Test
    fun twoBackchannelsFurtherApartThanTheSpanNeverAddUp() {
        val gate = gate()
        assertEquals(0, fires(gate, 6, 1.0f, loud))
        assertEquals(0, fires(gate, BargeInGate.SPAN_WINDOWS - 6, 0.1f, 500))
        assertEquals(0, fires(gate, 6, 1.0f, loud))
    }

    @Test
    fun confidentSpeechAtEchoLevelNeverFires() {
        assertEquals(0, fires(gate(), 40, 0.99f, echo))
    }

    @Test
    fun theEchoFloorIsLearnedFromTheReply() {
        val gate = gate()
        assertEquals(BargeInGate.DEFAULT_ECHO_FLOOR, gate.echoFloor())
        fires(gate, 20, 0.3f, 4_000)
        assertEquals(4_000, gate.echoFloor())
        assertEquals(1, fires(gate, sustain, 0.95f, 7_000))
    }

    @Test
    fun aJitteryStopFiresOnTheEighthQualifyingWindowInASpan() {
        val gate = gate()
        fires(gate, 20, 0.1f, 500)
        assertEquals(BargeInGate.MIN_LEVEL, gate.threshold())
        assertEquals(0, fires(gate, 7, 1.0f, 30_560))
        assertEquals(0, fires(gate, 2, 0.6f, 9_000))
        assertTrue(gate.firesOn(1.0f, 30_560, true))
    }

    @Test
    fun nothingFiresWhileTheReplyIsNotPlaying() {
        assertEquals(0, fires(gate(), 20, 0.99f, loud, playing = false))
    }

    @Test
    fun noSpeechAfterAFireIsASelfInterruptAndTwoTurnBargeInOff() {
        val gate = gate()
        assertEquals(1, fires(gate, sustain, 0.95f, loud))
        fires(gate, 60, 0.05f, 300)

        gate.onReplyStart()
        assertFalse(gate.disabled)
        assertEquals(1, fires(gate, sustain, 0.95f, loud))
        fires(gate, 60, 0.05f, 300)
        gate.onReplyStart()
        assertTrue(gate.disabled)
        assertEquals(0, fires(gate, 20, 0.99f, loud))
    }

    @Test
    fun onceOttoHasTalkedLongEnoughWithoutSettingItOffAnOldSelfInterruptIsForgotten() {
        val gate = gate()
        repeat(4) {
            assertEquals(1, fires(gate, sustain, 0.95f, loud))
            gate.onReplyResumed()
            assertEquals(0, fires(gate, BargeInGate.FORGET_WINDOWS, 0.3f, echo))
        }
    }

    @Test
    fun bargeInComesBackOnceOttoHasTalkedLongEnoughWithoutSettingItOff() {
        val gate = gateTurnedOff()
        assertEquals(0, fires(gate, BargeInGate.FORGET_WINDOWS, 0.3f, echo))
        assertEquals(1, fires(gate, sustain, 0.95f, loud))
    }

    @Test
    fun whileOttosOwnVoiceKeepsSettingItOffBargeInStaysOff() {
        val gate = gateTurnedOff()
        repeat(6) {
            assertEquals(0, fires(gate, BargeInGate.FORGET_WINDOWS / 2, 0.3f, echo))
            assertEquals(0, fires(gate, sustain, 0.95f, loud))
        }
    }

    @Test
    fun aFireThatTheUsersWordsFollowIsNotASelfInterruptHoweverLateTheyCome() {
        var userSpoke = 0
        val gate = BargeInGate { userSpoke }.apply { onReplyStart() }
        repeat(4) {
            assertEquals(1, fires(gate, sustain, 0.95f, loud))
            fires(gate, 60, 0.05f, 300)
            userSpoke++
            gate.onReplyStart()
        }
    }

    @Test
    fun wordsTheUserSaidBeforeAFireDoNotExcuseIt() {
        var userSpoke = 0
        val gate = BargeInGate { userSpoke }.apply { onReplyStart() }
        repeat(2) {
            userSpoke++
            assertEquals(1, fires(gate, sustain, 0.95f, loud))
            gate.onReplyResumed()
        }
        assertEquals(0, fires(gate, sustain, 0.95f, loud))
    }

    @Test
    fun speechContinuingAfterAFireIsARealInterrupt() {
        val gate = gate()
        repeat(3) {
            assertEquals(1, fires(gate, sustain, 0.95f, loud))
            fires(gate, 60, 0.9f, 20_000)
            gate.onReplyStart()
        }
    }

    @Test
    fun oneFirePerReply() {
        val gate = gate()
        assertEquals(1, fires(gate, sustain, 0.95f, loud))
        fires(gate, 60, 0.9f, 20_000)
        assertFalse(gate.firesOn(0.99f, loud, true))
    }

    @Test
    fun whenOttoPlaysAgainInsideHisEchoTailTheUserCanInterruptHimAtOnceAgainstTheSameEchoFloor() {
        val gate = gate()
        fires(gate, 20, 0.1f, 4_000)
        assertEquals(1, fires(gate, sustain, 0.95f, loud))
        gate.onReplyResumed()
        assertEquals(4_000, gate.echoFloor())
        assertEquals(1, fires(gate, sustain, 0.95f, loud))
    }

    @Test
    fun ottosOwnVoiceAfterHePlaysAgainIsNotTheUserTalkingOn() {
        val gate = gate()
        repeat(2) {
            assertEquals(1, fires(gate, sustain, 0.95f, loud))
            fires(gate, 10, 0.05f, 300)
            gate.onReplyResumed()
            fires(gate, 40, 0.9f, echo)
        }
        assertTrue(gate.disabled)
    }

    @Test
    fun twoSelfInterruptsTurnBargeInOffEvenWhenOttoPlaysAgainInsideHisEchoTail() {
        val gate = gate()
        repeat(2) {
            assertEquals(1, fires(gate, sustain, 0.95f, loud))
            gate.onReplyResumed()
        }
        assertTrue(gate.disabled)
        assertEquals(0, fires(gate, 20, 0.99f, loud))
    }

    @Test
    fun aShortLoudStopAgainstAQuietEchoFloorIsNotASelfInterrupt() {
        val gate = gate()
        repeat(3) {
            fires(gate, 20, 0.1f, 0)
            assertEquals(1, fires(gate, sustain, 1.0f, 22_914))
            fires(gate, 4, 0.9f, 15_000)
            fires(gate, 60, 0.05f, 200)
            gate.onReplyStart()
        }
    }

    @Test
    fun theReplyAfterABargeInDoesNotLearnTheUserStillTalking() {
        val gate = gate()
        fires(gate, 20, 0.1f, 500)
        assertEquals(1, fires(gate, sustain, 0.99f, 29_738))
        fires(gate, 60, 0.9f, 20_000)
        gate.onReplyEnd()

        gate.onReplyStart()
        assertEquals(500, gate.echoFloor())
        assertEquals(0, fires(gate, 8, 0.7f, 9_785))
        assertEquals(0, fires(gate, 12, 0.1f, 500))
        assertEquals(500, gate.echoFloor())
        assertEquals(1, fires(gate, sustain, 0.95f, 13_000))
    }

    @Test
    fun theGuardAfterTheUsersTurnEndsRunsOneSecondOfWindowsPlayedOrNot() {
        val gate = BargeInGate()
        gate.onUserTurnEnd()
        fires(gate, 20, 0.1f, 300, playing = false)
        gate.onReplyStart()
        fires(gate, 10, 0.7f, 9_785)
        assertEquals(BargeInGate.DEFAULT_ECHO_FLOOR, gate.echoFloor())
        fires(gate, 10, 0.1f, 500)
        assertEquals(500, gate.echoFloor())
        fires(gate, 10, 0.7f, 9_785)
        assertEquals(9_785, gate.echoFloor())
    }

    @Test
    fun aReplyTooShortToLearnKeepsThePreviousSeed() {
        val gate = gate()
        fires(gate, 20, 0.1f, 500)
        gate.onReplyEnd()
        gate.onReplyStart()
        fires(gate, BargeInGate.LEARN_WINDOWS - 1, 0.1f, 8_000)
        gate.onReplyEnd()
        gate.onReplyStart()
        assertEquals(500, gate.echoFloor())
    }

    @Test
    fun whileTheEchoCancellerWarmsUpASustainedVoiceIsIgnored() {
        val gate = gate().apply { startWarmUp() }
        assertEquals(0, fires(gate, sustain * 3, 0.95f, loud))
    }

    @Test
    fun theVoiceFiresOnceTheWarmUpIsOverAndOnlyPlayedWindowsCount() {
        val gate = gate().apply { startWarmUp() }
        fires(gate, 3 * BargeInGate.WARMUP_WINDOWS, 0.1f, 500, playing = false)
        assertEquals(0, fires(gate, sustain, 0.95f, loud))
        fires(gate, BargeInGate.WARMUP_WINDOWS - sustain, 0.1f, 500)
        assertEquals(1, fires(gate, sustain, 0.95f, loud))
        gate.onReplyResumed()
        assertFalse(gate.disabled)
    }
}
