package app.otto.voice

import app.otto.voice.demo.NoNameBook
import kotlin.random.Random
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.datetime.TimeZone

internal class LiveCall(
    private val scope: TestScope,
    turns: TurnDetection,
    vararg script: Pair<Long, LiveEvent>,
    val tools: FakeCarTools = FakeCarTools(results = mapOf(OttoTool.SummarizeLiveData.toolName to "Coolant 90 C."), snapshot = gtiWithACatalystCode),
    endsAtMs: Long? = null,
) {
    val clock = TestClock(scope.testScheduler.timeSource)
    val speaker = FakeSpeaker(clock)
    val voice = FakeSpeechToSpeech(clock, *script, endsAtMs = endsAtMs)
    val log = mutableListOf<String>()
    private val quietLog = VoiceLog {}
    private val timer = TurnTimer(scope.testScheduler.timeSource, RecordedMarks())
    private val issues = KnownIssues(FakeVehicleKnowledge(), scope.testScheduler.timeSource)
    private val facts = LiveFacts(tools, issues, FakeMemory(), CallName(NoNameBook, quietLog)) { TimeZone.UTC }
    private val liveTools = LiveTools(
        tools, issues, timer, unusedConsultant, quietLog, FeedbackTool(unusedFeedbackBox, RecentTurnMarks(), quietLog), { TimeZone.UTC },
        DriveCallWatch(), CallCards(), facts, SaveConfirmations(Random(1)),
    )
    val coordinator = LiveCallCoordinator(
        ScriptedVoice(quiet(CALL_MS.toInt())), turns, voice, speaker, ClipPicker(FakeClipLibrary(), Random(1)), facts, liveTools, tools::live, timer,
        VoiceLog { log += it },
    )

    suspend fun runFor(ms: Long) {
        val calling = scope.launch { coordinator.call() }
        delay(ms)
        calling.cancelAndJoin()
    }

    private companion object {
        const val CALL_MS = 8_000L
    }
}
