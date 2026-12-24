package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class TurnDetectorTest {
    private val marks = RecordedMarks()

    private suspend fun TestScope.heard(voice: ScriptedVoice, model: TurnEndModel, playing: () -> Boolean = { false }, words: WordsSoFar = WordsSoFar()): List<TurnEvent> {
        val detector = TurnDetector(voice, model, TurnTimer(testScheduler.timeSource, marks), words = words)
        return detector.events(voice.windows(), playing).toList()
    }

    @Test
    fun aClearFinishedScoreEndsTheTurnEarlyAndMarksIt() = runTest {
        val events = heard(ScriptedVoice(quiet(320), speech(640), quiet(1_000)), FakeTurnEndModel())
        assertEquals(listOf(TurnEvent.UserStarted(), TurnEvent.UserPaused, TurnEvent.UserFinished(TurnEndReason.Early)), events)
        assertEquals(listOf(TurnMark.EndOfTurn(TurnEndReason.Early, afterLastWord = 292.milliseconds, silenceHeard = 288.milliseconds)), marks.all<TurnMark.EndOfTurn>())
    }

    @Test
    fun wordsThatStopOnAnOpenWordHoldAFinishedScoreUntilTheBase() = runTest {
        val words = WordsSoFar()
        launch {
            delay(800)
            words.heard("my car shakes when I brake and")
        }
        val events = heard(ScriptedVoice(speech(640), quiet(1_000)), FakeTurnEndModel(score = 0.7f), words = words)
        assertEquals(TurnEvent.UserFinished(TurnEndReason.OpenWords), events.last())
        assertEquals(listOf(TurnMark.EndOfTurn(TurnEndReason.OpenWords, 704.milliseconds)), marks.all<TurnMark.EndOfTurn>())
    }

    @Test
    fun speakingAgainAfterAPauseIsPassedOn() = runTest {
        val events = heard(ScriptedVoice(speech(640), quiet(352), speech(320), quiet(3_000)), FakeTurnEndModel(score = 0.3f))
        assertEquals(listOf(TurnEvent.UserStarted(), TurnEvent.UserPaused, TurnEvent.UserKeptTalking), events.take(3))
    }

    @Test
    fun anUnfinishedScoreHoldsTheTurnPastTheBaseWait() = runTest {
        val events = heard(ScriptedVoice(speech(640), quiet(3_000)), FakeTurnEndModel(score = 0.1f))
        assertEquals(TurnEvent.UserFinished(TurnEndReason.Cap), events.last())
        assertTrue(marks.all<TurnMark.EndOfTurn>().single().afterLastWord > EndOfTurnPolicy.BASE_MS.milliseconds)
    }

    @Test
    fun theTurnEndModelHearsTheMomentBeforeTheUserStarted() = runTest {
        val voice = ScriptedVoice(quiet(320), speech(640), quiet(1_000))
        val model = FakeTurnEndModel()
        heard(voice, model)
        val before = model.lastTurn.takeWhile { voice.probabilityOf(it) < EndOfTurnPolicy.START_PROB }
        assertTrue(before.size * AudioWindow.MS >= 200)
    }

    @Test
    fun aFailingSmartTurnIsMarkedWithItsCauseThenFallsBackToSilence() = runTest {
        val events = heard(ScriptedVoice(speech(640), quiet(1_000)), FakeTurnEndModel(fails = true))
        assertEquals(TurnEvent.UserFinished(TurnEndReason.Fallback), events.last())
        assertEquals(
            listOf(
                TurnMark.TurnEndCheckFailed("IllegalStateException: smart turn failed"),
                TurnMark.EndOfTurn(TurnEndReason.Fallback, 704.milliseconds),
            ),
            marks.marks,
        )
    }

    @Test
    fun afterAFailedCheckTheCallStopsAskingTheModelAndLaterTurnsEndOnSilence() = runTest {
        val model = FakeTurnEndModel(fails = true)
        val events = heard(ScriptedVoice(speech(640), quiet(1_000), speech(640), quiet(1_000)), model)
        assertEquals(1, model.checks)
        assertEquals(listOf(TurnEndReason.Fallback, TurnEndReason.Fallback), events.filterIsInstance<TurnEvent.UserFinished>().map { it.reason })
        assertEquals(1, marks.all<TurnMark.TurnEndCheckFailed>().size)
    }

    @Test
    fun ottosOwnEchoNeverStartsAUserTurn() = runTest {
        val events = heard(ScriptedVoice(Heard(3_200, 0.9f, 4_000)), FakeTurnEndModel(), playing = { true })
        assertEquals(emptyList(), events)
    }

    @Test
    fun aShortSoundOverOttoStartsATurnWithNoBargeIn() = runTest {
        val events = heard(ScriptedVoice(echo(3_200), speech(480, level = 25_000), echo(1_000)), FakeTurnEndModel(), playing = { true })
        assertEquals(
            listOf(TurnEvent.UserStarted(via = TurnStartVia.Gate, quiet = 0.milliseconds), TurnEvent.UserPaused, TurnEvent.UserFinished(TurnEndReason.Early)),
            events,
        )
    }

    @Test
    fun theUserTalkingOnOverOttoBargesInAFourthOfASecondAfterTheTurnStarts() = runTest {
        val voice = ScriptedVoice(echo(3_200), speech(1_000, level = 25_000))
        val detector = TurnDetector(voice, FakeTurnEndModel(), TurnTimer(testScheduler.timeSource, marks))
        val events = detector.events(voice.windows()) { true }.map { it to testScheduler.currentTime }.toList()
        assertEquals(listOf(TurnEvent.UserStarted(via = TurnStartVia.Gate, quiet = 0.milliseconds), TurnEvent.BargeIn), events.map { it.first })
        assertEquals(listOf(3_200L + 256, 3_200L + 512), events.map { it.second })
    }

    @Test
    fun ottosEchoDoesNotKeepTheUsersTurnOpenWhileHeTalksOn() = runTest {
        val loudEcho = Heard(3_000, 0.9f, 4_000)
        val voice = ScriptedVoice(echo(3_200), speech(320, level = 25_000), loudEcho)
        val detector = TurnDetector(voice, FakeTurnEndModel(), TurnTimer(testScheduler.timeSource, marks))
        val ended = detector.events(voice.windows()) { true }.map { it to testScheduler.currentTime }.toList().single { it.first is TurnEvent.UserFinished }
        assertTrue(ended.second - (3_200 + 320) <= 500, "the turn ended ${ended.second - (3_200 + 320)} ms after the user's last word")
    }

    @Test
    fun aDipInTheUsersVoiceOverOttoIsNotTheEndOfTheirTurn() = runTest {
        val dip = Heard(2 * AudioWindow.MS, 0.9f, 4_000)
        val voice = ScriptedVoice(echo(3_200), speech(320, level = 25_000), dip, speech(160, level = 25_000), dip, speech(160, level = 25_000))
        val events = heard(voice, FakeTurnEndModel(), playing = { true })
        assertEquals(listOf(TurnEvent.UserStarted(via = TurnStartVia.Gate, quiet = 0.milliseconds), TurnEvent.BargeIn), events)
    }

    @Test
    fun howeverSoonOttoTalksOnAfterANoiseTheUserCanInterruptHimAtOnce() = runTest {
        for (quietMs in listOf(200, 640, 672, 704, 1_000)) {
            assertEquals(BargeInGate.SUSTAIN_MS.toLong(), interruptedAgainAfterMs(quietMs), "when he talked on after $quietMs ms")
        }
    }

    private suspend fun TestScope.interruptedAgainAfterMs(quietMs: Int): Long? {
        val interruptedAtMs = mutableListOf<Long>()
        var userTalksAtMs = 0L
        val windows = flow {
            emitAll(ScriptedVoice(echo(3_200), speech(BargeInGate.SUSTAIN_MS, level = 25_000), quiet(quietMs), echo(96)).windows())
            userTalksAtMs = testScheduler.currentTime
            emitAll(ScriptedVoice(speech(640, level = 25_000)).windows())
        }
        val playing = { interruptedAtMs.firstOrNull()?.let { testScheduler.currentTime >= it + quietMs } ?: true }
        TurnDetector(ScriptedVoice(), FakeTurnEndModel(), TurnTimer(testScheduler.timeSource, marks)).events(windows, playing).collect {
            if (it is TurnEvent.UserStarted || it == TurnEvent.BargeIn) interruptedAtMs += testScheduler.currentTime
        }
        return interruptedAtMs.getOrNull(1)?.let { it - userTalksAtMs }
    }

    @Test
    fun ottosEchoHeardJustAfterThePlaybackEndsNeverStartsAUserTurn() = runTest {
        val events = heard(ScriptedVoice(echo(3_200), Heard(320, 0.9f, 4_000), quiet(1_000)), FakeTurnEndModel(), playing = playingUntil(3_200))
        assertEquals(emptyList(), events)
    }

    @Test
    fun aUserTurnAfterOttosEchoTailStartsAsUsual() = runTest {
        val events = heard(ScriptedVoice(echo(3_200), quiet(960), speech(640), quiet(1_000)), FakeTurnEndModel(), playing = playingUntil(3_200))
        assertEquals(listOf(TurnEvent.UserStarted(quiet = 1_216.milliseconds), TurnEvent.UserPaused, TurnEvent.UserFinished(TurnEndReason.Early)), events)
    }

    @Test
    fun theUserSpeakingClearlyOverOttosEchoTailStartsATurnBeforeTheTailEndsWithNoBargeIn() = runTest {
        val voice = ScriptedVoice(echo(3_200), speech(640, level = 25_000), quiet(1_000))
        val detector = TurnDetector(voice, FakeTurnEndModel(), TurnTimer(testScheduler.timeSource, marks))
        val events = detector.events(voice.windows(), playingUntil(3_200)).map { testScheduler.currentTime to it }.toList()
        assertEquals(listOf(TurnEvent.UserStarted(via = TurnStartVia.Gate, quiet = 288.milliseconds), TurnEvent.UserPaused, TurnEvent.UserFinished(TurnEndReason.Early)), events.map { it.second })
        assertTrue(events.first().first < 3_200 + TurnDetector.ECHO_TAIL_MS)
    }

    @Test
    fun speechThatStartsInOttosEchoTailAndCarriesOnStartsATurnFromWhereItBegan() = runTest {
        val voice = ScriptedVoice(echo(3_200), quiet(96), Heard(800, 0.6f, 5_000), quiet(1_000))
        val detector = TurnDetector(voice, FakeTurnEndModel(), TurnTimer(testScheduler.timeSource, marks))
        val events = detector.events(voice.windows(), playingUntil(3_200)).map { testScheduler.currentTime to it }.toList()
        val (startedAt, started) = events.first()
        assertTrue(started is TurnEvent.UserStarted)
        assertTrue(started.preRollWindows * AudioWindow.MS >= startedAt - (3_200 + 96))
        assertEquals(EchoTailStart(onset = 128.milliseconds, peak = 5_000, floor = 4_000), started.fromEchoTail)
        assertEquals(TurnEvent.UserFinished(TurnEndReason.Early), events.last().second)
    }

    @Test
    fun shortAnswersStartedInOttosEchoTailDoNotCountAsOttoInterruptingHimself() = runTest {
        val shortAnswer = Heard(320, 0.9f, 10_000)
        val voice = ScriptedVoice(echo(3_200), shortAnswer, quiet(1_480), echo(2_000), shortAnswer, quiet(1_680), echo(1_000), speech(640, level = 10_000), quiet(1_000))
        val playing = { testScheduler.currentTime.let { it < 3_200 || it in 5_000 until 7_000 || it in 9_000 until 12_000 } }
        val events = heard(voice, FakeTurnEndModel(), playing)
        assertEquals(1, events.count { it == TurnEvent.BargeIn })
    }

    @Test
    fun aShortAnswerThatEndsInsideOttosEchoTailStartsNoTurnAndIsMarkedForTuning() = runTest {
        val events = heard(ScriptedVoice(echo(3_200), quiet(96), Heard(320, 0.6f, 5_000), quiet(1_000)), FakeTurnEndModel(), playing = playingUntil(3_200))
        assertEquals(emptyList(), events)
        assertEquals(listOf(TurnMark.EchoTailSpeech(320.milliseconds, at = 128.milliseconds, peak = 5_000, floor = 4_000)), marks.all<TurnMark.EchoTailSpeech>())
    }

    @Test
    fun tailSpeechQuieterThanTheEchoFloorThatRunsJustPastTheTailStartsNoTurn() = runTest {
        val events = heard(lateTailSpeech(level = 3_000), FakeTurnEndModel(), playing = playingUntil(3_200))
        assertEquals(emptyList(), events)
        assertEquals(1, marks.all<TurnMark.EchoTailSpeech>().size)
    }

    @Test
    fun tailSpeechAsLoudAsTheEchoFloorThatRunsJustPastTheTailStartsATurn() = runTest {
        val events = heard(lateTailSpeech(level = 4_000), FakeTurnEndModel(), playing = playingUntil(3_200))
        assertEquals(TurnStartVia.Vad, (events.first() as TurnEvent.UserStarted).via)
    }

    private fun lateTailSpeech(level: Int) = ScriptedVoice(echo(3_200), quiet(416), Heard(224, 0.6f, level), quiet(1_000))

    @Test
    fun aMicThatRestartsAfterAHoldStartsWithNoEchoTailLeftOver() = runTest {
        val voice = ScriptedVoice()
        val windows = flow {
            emitAll(ScriptedVoice(echo(3_200), quiet(96)).windows())
            delay(5_000)
            emitAll(ScriptedVoice(Heard(640, 0.6f, 5_000), quiet(1_000)).windows())
        }
        val detector = TurnDetector(voice, FakeTurnEndModel(), TurnTimer(testScheduler.timeSource, marks))
        val events = detector.events(windows, playingUntil(3_200)).toList()
        assertEquals(TurnEvent.UserStarted(), events.first())
    }

    @Test
    fun aHoldShorterThanAMicGapAsOttoStopsLeavesOnlyWhatRemainsOfHisEchoTail() = runTest {
        val voice = ScriptedVoice()
        val windows = flow {
            emitAll(ScriptedVoice(echo(3_200)).windows())
            delay(400)
            emitAll(ScriptedVoice(Heard(576, 0.6f, 5_000), quiet(1_000)).windows())
        }
        val detector = TurnDetector(voice, FakeTurnEndModel(), TurnTimer(testScheduler.timeSource, marks))
        val events = detector.events(windows, playingUntil(3_200)).toList()
        val started = events.first()
        assertTrue(started is TurnEvent.UserStarted, "events $events")
        assertEquals(EchoTailStart(onset = 432.milliseconds, peak = 5_000, floor = 4_000), started.fromEchoTail)
    }

    @Test
    fun ottosEchoCapturedJustAfterHeStopsButHeardLateInABurstStaysInHisEchoTail() = runTest {
        val voice = ScriptedVoice()
        val lastWords = Heard(AudioWindow.MS, 0.9f, 3_000)
        val windows = flow {
            emitAll(ScriptedVoice(echo(3_200)).windows())
            val captured = List(TurnDetector.ECHO_TAIL_MS / AudioWindow.MS) {
                delay(AudioWindow.MS.toLong())
                ScriptedVoice.windowOf(lastWords, ScriptedVoice.capturedNow())
            }
            captured.forEach { emit(it) }
            emitAll(ScriptedVoice(quiet(1_000)).windows())
        }
        val detector = TurnDetector(voice, FakeTurnEndModel(), TurnTimer(testScheduler.timeSource, marks))
        val events = detector.events(windows, playingUntil(3_200)).toList()
        assertEquals(emptyList(), events)
        assertEquals(listOf(TurnMark.EchoTailSpeech(608.milliseconds, at = 32.milliseconds, peak = 3_000, floor = 4_000)), marks.all<TurnMark.EchoTailSpeech>())
    }

    @Test
    fun theUserTalkingOverThePickupClipIsIgnoredWhileTheEchoCancellerWarmsUp() = runTest {
        val events = heard(ScriptedVoice(speech(320, level = 25_000)), FakeTurnEndModel(), playing = { true })
        assertEquals(emptyList(), events)
    }

    @Test
    fun aMicCutJustAfterSpeechEndsTheTurnAsMutedAndTheNextTurnStartsFresh() = runTest {
        val detector = TurnDetector(ScriptedVoice(), FakeTurnEndModel(), TurnTimer(testScheduler.timeSource, marks), micCuts = flow {
            delay(1_120)
            emit(Unit)
        })
        val windows = flow {
            emitAll(ScriptedVoice(quiet(320), speech(640)).windows())
            delay(1_000)
            emitAll(ScriptedVoice(speech(640), quiet(1_000)).windows())
        }
        val events = detector.events(windows) { false }.toList()
        assertEquals(
            listOf(TurnEvent.UserStarted(), TurnEvent.UserFinished(TurnEndReason.Muted), TurnEvent.MicCut, TurnEvent.UserStarted(), TurnEvent.UserPaused, TurnEvent.UserFinished(TurnEndReason.Early)),
            events,
        )
        assertEquals(TurnMark.EndOfTurn(TurnEndReason.Muted, afterLastWord = 160.milliseconds, silenceHeard = 0.milliseconds), marks.all<TurnMark.EndOfTurn>().first())
    }

    @Test
    fun aMuteDuringOttosEchoTailEndsTheTailSoSpeechAfterTheUnmuteStartsAsUsual() = runTest {
        val detector = TurnDetector(ScriptedVoice(), FakeTurnEndModel(), TurnTimer(testScheduler.timeSource, marks), micCuts = flow {
            delay(3_300)
            emit(Unit)
        })
        val windows = flow {
            emitAll(ScriptedVoice(echo(3_200), quiet(96)).windows())
            delay(200)
            emitAll(ScriptedVoice(Heard(640, 0.6f, 5_000), quiet(1_000)).windows())
        }
        val events = detector.events(windows, playingUntil(3_200)).map { testScheduler.currentTime to it }.toList()
        val (startedAt, started) = events.first { it.second is TurnEvent.UserStarted }
        assertEquals(TurnEvent.UserStarted(), started)
        assertTrue(startedAt <= 3_296 + 200 + EndOfTurnPolicy.CONFIRM_MS + AudioWindow.MS)
    }

    @Test
    fun aMicCutWithNoTurnOpenEndsNoTurnButIsStillPassedOn() = runTest {
        val detector = TurnDetector(ScriptedVoice(), FakeTurnEndModel(), TurnTimer(testScheduler.timeSource, marks), micCuts = flow {
            delay(500)
            emit(Unit)
        })
        val events = detector.events(ScriptedVoice(quiet(1_000), speech(640), quiet(1_000)).windows()) { false }.toList()
        assertEquals(listOf(TurnEvent.MicCut, TurnEvent.UserStarted(), TurnEvent.UserPaused, TurnEvent.UserFinished(TurnEndReason.Early)), events)
    }

    private fun TestScope.playingUntil(ms: Long): () -> Boolean = { testScheduler.currentTime < ms }
}
