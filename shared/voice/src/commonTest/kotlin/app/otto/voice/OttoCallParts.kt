package app.otto.voice

import app.otto.voice.demo.NoAppControl
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.datetime.TimeZone

class OttoCallParts(
    scope: TestScope,
    first: AudioMode,
    clips: ClipPicker = ClipPicker(FakeClipLibrary(), Random(1)),
    car: CarSnapshot = gtiWithACatalystCode,
    tools: CarTools = FakeCarTools(snapshot = car),
    val knowledge: FakeVehicleKnowledge = FakeVehicleKnowledge(),
    rounds: List<List<ModelEvent>> = listOf(listOf(ModelEvent.Text("You have one code, "), ModelEvent.Text("P0420."))),
    val routing: FakeAudioRouting = FakeAudioRouting(),
    val holds: MutableStateFlow<CallHold> = MutableStateFlow(CallHold.Released),
    microphone: Microphone = Microphone { emptyFlow() },
    val bluetooth: MutableStateFlow<Boolean> = MutableStateFlow(false),
    val refusals: MutableSharedFlow<Unit> = MutableSharedFlow(extraBufferCapacity = 1),
    silent: Set<String> = emptySet(),
    firstTokenMs: List<Long> = listOf(350),
    nextTokenMs: Long = 0,
    failingRounds: Map<Int, Exception> = emptyMap(),
    alertCap: AlertCap? = null,
    talkLedger: TalkLedger? = null,
    accounts: AccountWatch = AccountWatch {},
    heard: List<String> = listOf("Any codes on my car?"),
    app: AppControl = NoAppControl,
    guestReads: GuestReads = noGuestReads,
    voice: () -> OttoVoice = { OttoVoice.Standard },
) {
    val clock = TestClock(scope.testScheduler.timeSource)
    val speaker = FakeSpeaker(clock)
    val textToSpeech = FakeTextToSpeech(clock, silent = silent)
    val model = FakeLanguageModel(clock, rounds, firstTokenMs = firstTokenMs, nextTokenMs = nextTokenMs, failingRounds = failingRounds)
    val log = mutableListOf<String>()
    val speechToText = FakeSpeechToText(clock, heard = heard)
    val call = OttoCall(
        first,
        CallAudio(microphone, speaker, routing, holds, bluetooth, refusals),
        VoiceVendors(
            speechToText = speechToText,
            model = model,
            textToSpeech = textToSpeech,
            voiceActivity = ScriptedVoice(),
            turnEndModel = FakeTurnEndModel(),
            consultant = unusedConsultant,
            feedback = unusedFeedbackBox,
            alertCap = alertCap,
            talkLedger = talkLedger,
            accounts = accounts,
            voice = voice,
        ),
        clips,
        tools,
        guestReads,
        knowledge,
        FakeMemory(),
        CallLog(VoiceLog { log += it }),
        { TimeZone.UTC },
        scope.testScheduler.timeSource,
        app = app,
    )
}
