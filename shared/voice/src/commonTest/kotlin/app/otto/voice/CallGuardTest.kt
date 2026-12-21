package app.otto.voice

import app.otto.model.TemperatureUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

internal class CallGuardTest : CoordinatedCallTest() {
    private val talk = RecordedTalk()
    private val california = TimeZone.of("America/Los_Angeles")
    private val pickup = otto(FakeSpeechOut.pickup.words)
    private val stillThere = otto(FakeSpeechOut.stillThere.words)

    private fun guard(zone: TimeZone = california) = CallGuard(talk, { zone })

    @Test
    fun aQuietLineAsksStillThereAfterThirtySecondsThenSaysGoodbyeAndHangsUpAfterSixty() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns(), voice = ScriptedVoice(quiet(120_000)), guard = guard())
        val seen = call.transcriptAt(30_000, 32_000, 61_000)
        call.coordinator.call()
        assertEquals(listOf(listOf(pickup), listOf(pickup, stillThere), listOf(pickup, stillThere)), seen)
        assertEquals(listOf(pickup, stillThere, otto("Goodbye, idle.")), call.coordinator.transcript.value.untimed())
        assertEquals(listOf<Goodbye>(Goodbye.Idle), call.speechOut.goodbyes)
        assertEquals(listOf(FakeSpeechOut.stillThere.words), call.answerer.said)
        assertTrue(call.clock.nowMs in 61_000L..64_000L, "the call ended at ${call.clock.nowMs} ms")
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun withTheVoiceDetectorAQuietLineAfterAnAnswerStillEndsWithTheIdleGoodbye() = runTest {
        val voice = ScriptedVoice(quiet(1_000), speech(1_500), quiet(120_000))
        val detector = TurnDetector(voice, FakeTurnEndModel(), TurnTimer(testScheduler.timeSource, RecordedMarks()))
        val call = CoordinatedCall(this, detector, voice = voice, guard = guard())
        call.coordinator.call()
        assertEquals(listOf("Any codes on my car?"), call.answerer.asked)
        assertEquals(listOf<Goodbye>(Goodbye.Idle), call.speechOut.goodbyes)
        assertEquals(1, call.coordinator.transcript.value.untimed().count { it == stillThere })
        assertTrue(call.clock.nowMs < 70_000L, "the call ended at ${call.clock.nowMs} ms")
    }

    @Test
    fun theUserSpeakingAfterStillThereKeepsTheCallOpen() = runTest {
        val turn = ScriptedTurns(40_000L to TurnEvent.UserStarted(), 41_000L to TurnEvent.UserFinished(TurnEndReason.Early))
        val call = CoordinatedCall(this, turn, voice = ScriptedVoice(quiet(70_000)), guard = guard())
        call.coordinator.call()
        assertEquals(emptyList(), call.speechOut.goodbyes)
        assertEquals(1, call.coordinator.transcript.value.untimed().count { it == stillThere })
        assertTrue(call.clock.nowMs >= 69_000L, "the call ended at ${call.clock.nowMs} ms, before the microphone stopped")
    }

    @Test
    fun aCallWithNoGuardNeverAsksOrHangsUp() = runTest {
        val call = CoordinatedCall(this, ScriptedTurns(), voice = ScriptedVoice(quiet(120_000)))
        call.coordinator.call()
        assertEquals(listOf(pickup), call.coordinator.transcript.value.untimed())
        assertEquals(emptyList(), call.speechOut.goodbyes)
    }

    @Test
    fun talkCountsTheUsersSpeechAndOttosButNotTheOpenLine() = runTest {
        val turn = ScriptedTurns(1_000L to TurnEvent.UserStarted(), 3_000L to TurnEvent.UserFinished(TurnEndReason.Early))
        val call = CoordinatedCall(this, turn, voice = ScriptedVoice(quiet(20_000)), guard = guard())
        call.coordinator.call()
        val (_, talked) = talk.reports.single()
        assertTrue(talked.inWholeMilliseconds in 2_700L..2_850L, "the 800 ms pickup and the 2 s turn talked $talked")
    }

    @Test
    fun ottoSpeakingADrivingAlertIsNotTalkButHisAnswerToTheUserIs() = runTest {
        val turn = ScriptedTurns(1_000L to TurnEvent.UserStarted(), 3_000L to TurnEvent.UserFinished(TurnEndReason.Early))
        val call = CoordinatedCall(this, turn, voice = ScriptedVoice(quiet(20_000)), sentenceAudio = 2.seconds, replyAudioPlays = true, guard = guard())
        launch {
            delay(10_000)
            call.coordinator.alerted(RaisedAlert(CarAlert.HotEngine(coolant = 117, limit = 115, unit = TemperatureUnit.Celsius)) {}, promised = true)
        }
        call.coordinator.call()
        assertEquals(2, call.answerer.turns.size)
        val (_, talked) = talk.reports.single()
        assertTrue(talked.inWholeMilliseconds in 6_700L..6_900L, "the 800 ms pickup, the 2 s turn, and the 4 s answer talked $talked")
    }

    @Test
    fun talkIsReportedEveryThirtySecondsOfTalkAndAtTheEndUnderOneCallId() = runTest {
        val turn = ScriptedTurns(1_000L to TurnEvent.UserStarted(), 70_000L to TurnEvent.UserFinished(TurnEndReason.Early))
        val call = CoordinatedCall(this, turn, voice = ScriptedVoice(quiet(72_000)), guard = guard())
        call.coordinator.call()
        assertEquals(1, talk.reports.map { it.first }.distinct().size)
        val seconds = talk.reports.map { it.second.inWholeSeconds }
        assertEquals(listOf(30L, 60L), seconds.dropLast(1))
        assertTrue(seconds.last() in 69L..70L, "the last report said $seconds")
    }

    @Test
    fun aLongCallWrapsUpAtTheFirstQuietMomentAfterFifteenMinutes() = runTest {
        val turns = (0 until 50).flatMap { listOf(it * 20_000L + 1_000 to TurnEvent.UserStarted(), it * 20_000L + 2_000 to TurnEvent.UserFinished(TurnEndReason.Early)) }
        val call = CoordinatedCall(this, ScriptedTurns(*turns.toTypedArray()), voice = ScriptedVoice(quiet(17 * 60_000)), guard = guard())
        call.coordinator.call()
        assertEquals(listOf<Goodbye>(Goodbye.LongCall), call.speechOut.goodbyes)
        assertEquals(otto("Goodbye, long_call."), call.coordinator.transcript.value.untimed().last())
        assertTrue(call.clock.nowMs in 15.minutes.inWholeMilliseconds..15.minutes.inWholeMilliseconds + 5_000, "the call ended at ${call.clock.nowMs} ms")
    }

    @Test
    fun keysRefusedWithAResetTimeSayWhenTheMinutesResetInThePhonesZone() = runTest {
        val midnightUtc = Instant.parse("2026-12-19T00:00:00Z")
        val call = CoordinatedCall(this, twoTurns, modelRefusal = DailyLimitReached(midnightUtc), guard = guard(california))
        call.coordinator.call()
        assertEquals(listOf<Goodbye>(Goodbye.OutOfMinutes(ResetHour(16))), call.speechOut.goodbyes)
        assertEquals(CallState.Ended, call.coordinator.state.value)
        assertEquals(1, talk.reports.size)
    }

    @Test
    fun theMonthlyCapNeverSaysAnHourToday() = runTest {
        val refusal = DailyLimitReached(Instant.parse("2027-01-01T00:00:00Z"), UsageLimit.ThisMonthsSpend)
        val call = CoordinatedCall(this, twoTurns, modelRefusal = refusal, guard = guard(california))
        call.coordinator.call()
        assertEquals(listOf<Goodbye>(Goodbye.OutOfMinutes(resetsAt = null)), call.speechOut.goodbyes)
    }

    @Test
    fun aKeyCapSaysTodaysLimitNotTodaysMinutes() = runTest {
        val refusal = DailyLimitReached(Instant.parse("2026-12-19T00:00:00Z"), UsageLimit.TodaysKeys)
        val call = CoordinatedCall(this, twoTurns, modelRefusal = refusal, guard = guard(california))
        call.coordinator.call()
        assertEquals(listOf<Goodbye>(Goodbye.DailyLimit), call.speechOut.goodbyes)
    }

    @Test
    fun aResetThatIsNotOnTheHourInThePhonesZoneSaysNoTime() = runTest {
        val call = CoordinatedCall(this, twoTurns, modelRefusal = DailyLimitReached(Instant.parse("2026-12-19T00:00:00Z")), guard = guard(TimeZone.of("Asia/Kolkata")))
        call.coordinator.call()
        assertEquals(listOf<Goodbye>(Goodbye.OutOfMinutes(resetsAt = null)), call.speechOut.goodbyes)
    }
}
