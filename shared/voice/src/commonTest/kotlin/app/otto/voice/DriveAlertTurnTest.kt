package app.otto.voice

import app.otto.model.TemperatureUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import kotlinx.coroutines.test.runTest

internal class DriveAlertTurnTest : CoordinatedCallTest() {
    private val heat = CarAlert.HotEngine(coolant = 117, limit = 115, unit = TemperatureUnit.Celsius)
    private val misfire = CarAlert.NewCodes(listOf(NewCarCode(CarCode("P0301", "Cylinder 1 misfire detected"), pending = true)))
    private val lean = CarAlert.NewCodes(listOf(NewCarCode(CarCode("P0171", "System too lean, bank 1"), pending = false)))
    private val trim = CarAlert.TrimMoved(bank = 1, from = 3.0, to = 15.0)
    private val heardQuestion = ModelMessage.UserSaid("Any codes on my car?")
    private val aTurnThenQuiet = ScriptedTurns(
        1_000L to TurnEvent.UserStarted(),
        2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
        400_000L to TurnEvent.MicCut,
    )

    private val unsaid = mutableListOf<Pair<CarAlert, AlertUnsaid>>()

    private fun drive(vararg alerts: CarAlert) = ModelMessage.AppNoticed.Drive(alerts.toList())

    private fun raised(alert: CarAlert) = RaisedAlert(alert) { unsaid += alert to it }

    private fun CoordinatedCall.raise(atMs: Long, vararg alerts: CarAlert) = scope.launch {
        delay(atMs - clock.nowMs)
        alerts.forEach { coordinator.alerted(raised(it), promised = true) }
    }

    @Test
    fun anAlertWhileOttoIsQuietIsItsOwnTurnWithNoUserLine() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet)
        call.raise(10_000, heat)
        call.coordinator.call()
        assertEquals(listOf(heardQuestion, drive(heat)), call.answerer.turns)
        assertEquals(listOf("Any codes on my car?"), call.coordinator.transcript.value.filter { it.who == TranscriptLine.Who.User }.map { it.text })
        assertEquals(1, call.marks.all<TurnMark.AppTurn>().size)
    }

    @Test
    fun anAlertWhileTheUserIsTalkingWaitsForOttosReply() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet)
        call.raise(1_500, heat)
        call.coordinator.call()
        assertEquals(listOf(heardQuestion, drive(heat)), call.answerer.turns)
        assertTrue(call.answerer.turnsAtMs[1] >= 2_800, "alert turn at ${call.answerer.turnsAtMs}")
    }

    @Test
    fun anAlertWhileOttoSpeaksWaitsForHisWordsToEndAndCutsNothing() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet, sentenceAudio = 2_000.milliseconds, replyAudioPlays = true)
        call.raise(3_000, heat)
        call.coordinator.call()
        assertEquals(listOf(heardQuestion, drive(heat)), call.answerer.turns)
        assertTrue(call.answerer.turnsAtMs[1] >= 4_800, "alert turn at ${call.answerer.turnsAtMs}")
        assertTrue(call.speechOut.stoppedAtMs.none { it < 4_800 }, "stopped at ${call.speechOut.stoppedAtMs}")
    }

    @Test
    fun alertsThatWaitTogetherAreOneTurnWithOverheatingFirst() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet)
        call.raise(2_300, misfire, heat)
        call.coordinator.call()
        assertEquals(listOf(heardQuestion, drive(heat, misfire)), call.answerer.turns)
    }

    @Test
    fun newCodesThatWaitTogetherAreJoined() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet)
        call.raise(2_300, misfire, lean)
        call.coordinator.call()
        assertEquals(drive(CarAlert.NewCodes(misfire.codes + lean.codes)), call.answerer.turns.last())
    }

    @Test
    fun anAlertDuringAHoldIsSpokenOnResume() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet)
        launch {
            delay(5_000)
            call.coordinator.hold()
            delay(500)
            call.coordinator.alerted(raised(heat), promised = true)
            delay(1_500)
            call.coordinator.resume()
        }
        call.coordinator.call()
        assertEquals(listOf(heardQuestion, drive(heat)), call.answerer.turns)
        assertTrue(call.answerer.turnsAtMs[1] >= 7_000, "alert turn at ${call.answerer.turnsAtMs}")
    }

    @Test
    fun aLongHoldDropsAStaleTrimAlertButKeepsANewCode() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet)
        launch {
            delay(5_000)
            call.coordinator.hold()
            call.coordinator.alerted(raised(trim), promised = true)
            call.coordinator.alerted(raised(misfire), promised = true)
            delay(3.minutes)
            call.coordinator.resume()
        }
        call.coordinator.call()
        assertEquals(listOf(heardQuestion, drive(misfire)), call.answerer.turns)
        assertEquals(listOf<Pair<CarAlert, AlertUnsaid>>(trim to AlertUnsaid.Stale), unsaid)
    }

    @Test
    fun aLongHoldKeepsOverheatingAndSaysItWasEarlier() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet)
        launch {
            delay(5_000)
            call.coordinator.hold()
            call.coordinator.alerted(raised(heat), promised = true)
            delay(5.minutes)
            call.coordinator.resume()
        }
        call.coordinator.call()
        assertEquals(listOf(heardQuestion, drive(heat.copy(earlier = true))), call.answerer.turns)
    }

    @Test
    fun trimAlertsOfTwoBanksWaitSideBySide() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet)
        val bankTwo = CarAlert.TrimBeyond(bank = 2, total = -27.0, heldFor = 10.seconds)
        call.raise(2_300, bankTwo, trim)
        call.coordinator.call()
        assertEquals(drive(trim, bankTwo), call.answerer.turns.last())
    }

    @Test
    fun anAlertAndAnAllowThatWaitTogetherAreSpokenAlertFirst() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet)
        launch {
            delay(2_300)
            call.answerer.owesAppTurn = true
            call.coordinator.notice(ModelMessage.AppNoticed.BluetoothAllowed)
            call.coordinator.alerted(raised(heat), promised = true)
        }
        call.coordinator.call()
        assertEquals(listOf(heardQuestion, drive(heat), ModelMessage.AppNoticed.BluetoothAllowed), call.answerer.turns)
    }

    @Test
    fun aDriveTurnThatFailsOncePlaysNoApologyAndIsTriedAgain() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns(60_000L to TurnEvent.MicCut), modelTimeouts = 1)
        call.raise(10_000, heat)
        call.coordinator.call()
        assertEquals(listOf<ModelMessage.FromUser>(drive(heat), drive(heat)), call.answerer.turns)
        assertEquals(emptyList(), call.speechOut.apologisedTo)
        assertEquals(emptyList(), unsaid)
    }

    @Test
    fun aDriveTurnThatFailsTwiceIsReportedUnsaid() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns(60_000L to TurnEvent.MicCut), modelTimeouts = 2)
        call.raise(10_000, heat)
        call.coordinator.call()
        assertEquals(2, call.answerer.turns.size)
        assertEquals(listOf<Pair<CarAlert, AlertUnsaid>>(heat to AlertUnsaid.Failed), unsaid)
    }

    @Test
    fun aFailedDriveTurnIsTriedAgainWhenAnotherAlertWaits() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns(60_000L to TurnEvent.MicCut), modelTimeouts = 1)
        call.raise(10_000, heat)
        call.raise(10_050, misfire)
        call.coordinator.call()
        assertEquals(2, call.answerer.turns.count { heat in (it as ModelMessage.AppNoticed.Drive).alerts }, "turns ${call.answerer.turns}")
        assertTrue(call.answerer.turns.any { misfire in (it as ModelMessage.AppNoticed.Drive).alerts }, "turns ${call.answerer.turns}")
        assertEquals(emptyList(), unsaid)
    }

    @Test
    fun aDriveTurnCutByTheUserBeforeItsFirstAudioIsSpokenAfterTheirReply() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns(60_000L to TurnEvent.MicCut))
        call.raise(10_000, heat)
        launch {
            delay(10_100)
            call.coordinator.type("How's the oil?")
        }
        call.coordinator.call()
        assertEquals(listOf(drive(heat), ModelMessage.UserSaid("How's the oil?"), drive(heat)), call.answerer.turns)
        assertEquals(emptyList(), unsaid)
    }

    @Test
    fun aNoiseWhileOttoThinksAboutAnAlertLetsHimSayItOnce() = runTest {
        val turns = ScriptedTurns(3_101L to TurnEvent.UserStarted(), 3_500L to TurnEvent.UserFinished(TurnEndReason.Early), 60_000L to TurnEvent.MicCut)
        val call = CoordinatedCall(this, turns, heard = listOf(""), sentenceAudio = 2_000.milliseconds, replyAudioPlays = true)
        call.raise(3_000, heat)
        call.coordinator.call()
        assertEquals(listOf<ModelMessage.FromUser>(drive(heat)), call.answerer.turns)
        assertEquals(listOf("You have ", "one code."), call.speechOut.spoken)
        assertEquals(emptyList(), unsaid)
    }

    @Test
    fun aHoldThatCutsADriveTurnBeforeItsFirstAudioSpeaksItOnResume() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns(400_000L to TurnEvent.MicCut))
        call.raise(10_000, heat)
        launch {
            delay(10_100)
            call.coordinator.hold()
            delay(5.minutes)
            call.coordinator.resume()
        }
        call.coordinator.call()
        assertEquals(listOf<ModelMessage.FromUser>(drive(heat), drive(heat.copy(earlier = true))), call.answerer.turns)
        assertTrue(call.answerer.turnsAtMs[1] >= 310_100, "alert turns at ${call.answerer.turnsAtMs}")
    }

    @Test
    fun aHoldOneSecondIntoTheAlertsAudioSpeaksItAgainOnResume() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns(400_000L to TurnEvent.MicCut), sentenceAudio = 2_000.milliseconds, replyAudioPlays = true)
        call.raise(10_000, heat)
        launch {
            delay(11_000)
            call.coordinator.hold()
            delay(5_000)
            call.coordinator.resume()
        }
        call.coordinator.call()
        assertEquals(listOf<ModelMessage.FromUser>(drive(heat), drive(heat)), call.answerer.turns)
        assertTrue(call.answerer.turnsAtMs[1] >= 16_000, "alert turns at ${call.answerer.turnsAtMs}")
    }

    @Test
    fun aHoldMidAlertTellsTheModelOnlyTheWordsTheUserHeard() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns(400_000L to TurnEvent.MicCut), sentenceAudio = 2_000.milliseconds, replyAudioPlays = true)
        call.raise(10_000, heat)
        launch {
            delay(13_000)
            call.coordinator.hold()
            delay(5_000)
            call.coordinator.resume()
        }
        call.coordinator.call()
        assertEquals(listOf<ModelMessage.FromUser>(drive(heat), drive(heat)), call.answerer.turns)
        assertEquals(listOf("You have ".length), call.answerer.heard, "heard ${call.answerer.heard}")
    }

    @Test
    fun aHoldAfterTheAlertWasHeardSpeaksItOnce() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns(400_000L to TurnEvent.MicCut), sentenceAudio = 2_000.milliseconds, replyAudioPlays = true)
        call.raise(10_000, heat)
        launch {
            delay(20_000)
            call.coordinator.hold()
            delay(5_000)
            call.coordinator.resume()
        }
        call.coordinator.call()
        assertEquals(listOf<ModelMessage.FromUser>(drive(heat)), call.answerer.turns)
    }

    @Test
    fun aHangUpDuringTheAlertsAudioReportsItUnsaid() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns(11_000L to TurnEvent.MicCut), sentenceAudio = 2_000.milliseconds, replyAudioPlays = true)
        call.raise(10_000, heat)
        call.coordinator.call()
        assertEquals(listOf<Pair<CarAlert, AlertUnsaid>>(heat to AlertUnsaid.CallEnded), unsaid)
    }

    @Test
    fun aSpeakerThatFailsAtHangUpStillReportsTheAlertAndEndsTheCall() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns(400_000L to TurnEvent.MicCut), sentenceAudio = 2_000.milliseconds, replyAudioPlays = true)
        call.raise(10_000, heat)
        var ended: Throwable? = null
        val calling = launch {
            try {
                call.coordinator.call()
            } catch (e: Throwable) {
                ended = e
            }
        }
        delay(11_000)
        call.speechOut.broken = true
        calling.cancel()
        calling.join()
        assertEquals("the speaker failed", ended?.message)
        assertEquals(listOf<Pair<CarAlert, AlertUnsaid>>(heat to AlertUnsaid.CallEnded), unsaid)
        assertEquals(CallState.Dropped, call.coordinator.state.value)
        assertEquals(1, call.speechToText.closes)
    }

    @Test
    fun anAlertStillWaitingWhenTheCallEndsIsReportedUnsaidUnlessItWasNeverPromised() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns(30_000L to TurnEvent.MicCut))
        launch {
            delay(5_000)
            call.coordinator.hold()
            call.coordinator.alerted(raised(heat), promised = true)
            call.coordinator.alerted(raised(trim), promised = false)
        }
        call.coordinator.call()
        assertEquals(emptyList(), call.answerer.turns)
        assertEquals(listOf<Pair<CarAlert, AlertUnsaid>>(heat to AlertUnsaid.CallEnded), unsaid)
    }

    @Test
    fun anAlertAfterTheCallEndedIsRefused() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns(30_000L to TurnEvent.MicCut))
        call.coordinator.call()
        assertFalse(call.coordinator.alerted(raised(heat), promised = true))
        assertEquals(emptyList(), unsaid)
    }

    @Test
    fun newCodesJoinedWhileWaitingAreReportedUnsaidOnce() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns(30_000L to TurnEvent.MicCut))
        val reposted = mutableListOf<List<String>>()
        launch {
            delay(5_000)
            call.coordinator.hold()
            call.coordinator.alerted(RaisedAlert(misfire, CodesNotice(listOf("P0301"), reposted)), promised = true)
            call.coordinator.alerted(RaisedAlert(lean, CodesNotice(listOf("P0171"), reposted)), promised = true)
        }
        call.coordinator.call()
        assertEquals(listOf(listOf("P0301", "P0171")), reposted)
    }

    private class CodesNotice(private val codes: List<String>, private val reposted: MutableList<List<String>>) : AlertNotice {
        override fun repost(why: AlertUnsaid) {
            reposted += codes
        }

        override fun joined(newer: AlertNotice): AlertNotice = CodesNotice(codes + (newer as CodesNotice).codes, reposted)
    }

    @Test
    fun anAlertTakenInJustAsTheCallHangsUpIsReportedUnsaid() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns(400_000L to TurnEvent.MicCut))
        val calling = launch { call.coordinator.call() }
        delay(10_000)
        assertTrue(call.coordinator.alerted(raised(heat), promised = true))
        yield()
        calling.cancel()
        calling.join()
        assertEquals(listOf<Pair<CarAlert, AlertUnsaid>>(heat to AlertUnsaid.CallEnded), unsaid)
    }

    @Test
    fun aSpokenAlertIsNeverReportedUnsaid() = runTest {
        val call = CoordinatedCall(this, aTurnThenQuiet)
        call.raise(10_000, heat)
        call.coordinator.call()
        assertEquals(emptyList(), unsaid)
    }

    @Test
    fun aDriveTurnTheAlertCapRefusesIsTriedOnceMoreThenReportedUnsaidAndTheCallAnswersTheNextQuestion() = runTest {
        val alertThenATurn = ScriptedTurns(
            20_000L to TurnEvent.UserStarted(),
            21_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            60_000L to TurnEvent.MicCut,
        )
        val call = CoordinatedCall(this, alertThenATurn, driveRefusal = VendorFailure(VendorWait.ModelFirstToken, Exception("model refused: alert_turn_limit")))
        call.raise(10_000, heat)
        call.coordinator.call()
        assertEquals(listOf(drive(heat), drive(heat), heardQuestion), call.answerer.turns)
        assertEquals(listOf<Pair<CarAlert, AlertUnsaid>>(heat to AlertUnsaid.Failed), unsaid)
        assertEquals(emptyList(), call.speechOut.apologisedTo)
        assertEquals("You have one code.", call.coordinator.transcript.value.last().text)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aDriveTurnIsSpokenWithTheDriveAsker() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns(30_000L to TurnEvent.MicCut))
        call.raise(10_000, heat)
        call.coordinator.call()
        assertEquals(listOf(TurnAsker.Drive), call.speechOut.askers)
        assertTrue(call.answerer.turnsAtMs.single() < 10_000 + 1.seconds.inWholeMilliseconds)
    }
}
