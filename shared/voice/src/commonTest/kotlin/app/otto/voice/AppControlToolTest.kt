package app.otto.voice

import app.otto.model.CarDetails
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class AppControlToolTest {
    private val log = mutableListOf<String>()
    private val okay = listOf(ModelEvent.Text("Okay."))

    private fun control(vararg arguments: Pair<String, String>) = listOf(ModelEvent.ToolCall("control_app", mapOf(*arguments)))

    private fun set(setting: String, value: String) = control("action" to "set_setting", "setting" to setting, "value" to value)

    private inner class Talk(
        scope: TestScope,
        vararg rounds: List<ModelEvent>,
        app: AppControl = FakeAppControl(),
        line: LineControl = FakeLineControl(),
        car: CarTools = FakeCarTools(snapshot = gtiWithACatalystCode),
    ) {
        private val model = FakeLanguageModel(TestClock(scope.testScheduler.timeSource), rounds.toList())
        private val voiceLog = VoiceLog { log += it }
        val otto = ModelAndTools(
            model, car, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(scope.testScheduler.timeSource, RecentTurnMarks()), unusedConsultant, voiceLog,
            SaveConfirmations(Random(1)), FeedbackTool(FakeFeedbackBox(), RecentTurnMarks(), voiceLog), { TimeZone.UTC },
            control = AppControlTool(app, line, CallHangUp(), car, voiceLog),
        )

        suspend fun say(words: String) = otto.answer(ModelMessage.UserSaid(words)).words()

        fun told(): List<String> = model.asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().map { it.result }
    }

    private suspend fun TestScope.told(vararg arguments: Pair<String, String>, app: AppControl = FakeAppControl(), line: LineControl = FakeLineControl(), car: CarTools = FakeCarTools(snapshot = gtiWithACatalystCode)): String {
        val talk = Talk(this, control(*arguments), okay, app = app, line = line, car = car)
        talk.say("Do it.")
        return talk.told().single()
    }

    @Test
    fun eachScreenThatBelongsToNoCarOpensByItsName() = runTest {
        val app = FakeAppControl()
        AskedScreen.entries.forEach { screen ->
            assertContains(told("action" to "open_screen", "screen" to screen.wire, app = app), "is open on the phone")
        }
        assertEquals<List<ScreenAsk>>(AskedScreen.entries.map { ScreenAsk.Open(it) }, app.asks)
    }

    @Test
    fun eachCarScreenOpensForTheCarOfThisCall() = runTest {
        val app = FakeAppControl()
        AskedCarScreen.entries.forEach { told("action" to "open_screen", "screen" to it.wire, app = app) }
        val car = checkNotNull(gtiWithACatalystCode.id)
        assertEquals<List<ScreenAsk>>(AskedCarScreen.entries.map { ScreenAsk.Open(AskedCarPage(car, it)) }, app.asks)
    }

    @Test
    fun aSharePageIsOpenButNothingIsSharedYet() = runTest {
        val answer = told("action" to "open_screen", "screen" to "share_scan")
        assertContains(answer, "Nothing is shared until the user taps Share")
    }

    @Test
    fun aCarScreenNeedsACarOfTheUsersOwn() = runTest {
        val app = FakeAppControl()
        val guest = CarSnapshot.Guest(GuestCar(CarDetails.None, GuestReason.Friend))
        assertContains(told("action" to "open_screen", "screen" to "codes", app = app, car = FakeCarTools(snapshot = CarSnapshot.NoCar)), "no car in the garage yet")
        assertContains(told("action" to "open_screen", "screen" to "codes", app = app, car = FakeCarTools(snapshot = guest)), "not in the garage")
        assertEquals(emptyList(), app.asks)
    }

    @Test
    fun ottoNeverSaysAScreenIsOpenWhenNoScreenShowedIt() = runTest {
        val waysToFail = ScreenAnswer.entries - ScreenAnswer.Done
        val asks = listOf(
            arrayOf("action" to "open_screen", "screen" to "home"), arrayOf("action" to "open_screen", "screen" to "share_scan"),
            arrayOf("action" to "take_photo"), arrayOf("action" to "choose_photo"), arrayOf("action" to "show_chat"), arrayOf("action" to "find_adapter"),
        )
        waysToFail.forEach { answer ->
            asks.forEach { ask ->
                val told = told(*ask, app = FakeAppControl(screen = answer))
                assertTrue(told.startsWith("Not done: "), "$answer ${ask.toList()} $told")
            }
        }
    }

    @Test
    fun photosTheChatAndTheAdapterSearchReachTheScreenAndLeaveTheTapsToTheUser() = runTest {
        val app = FakeAppControl()
        assertContains(told("action" to "take_photo", app = app), "The user takes the photo")
        assertContains(told("action" to "choose_photo", app = app), "The user picks the photo")
        assertContains(told("action" to "show_chat", app = app), "chat is open")
        assertContains(told("action" to "find_adapter", app = app), "The user taps their adapter")
        assertEquals<List<ScreenAsk>>(listOf(ScreenAsk.TakePhoto, ScreenAsk.ChoosePhoto, ScreenAsk.ShowChat, ScreenAsk.FindAdapter), app.asks)
    }

    @Test
    fun mutingSaysToTapMuteToTurnTheMicBackOn() = runTest {
        val line = FakeLineControl(AudioMode.Speaker)
        assertContains(told("action" to "mute", line = line), "tap Mute")
        assertEquals(listOf(true), line.mutes)
    }

    @Test
    fun theSpeakerTurnsOnAndOffByVoice() = runTest {
        val line = FakeLineControl(AudioMode.Handset)
        assertEquals("The speaker is on.", told("action" to "speaker_on", line = line))
        assertEquals(AudioMode.Speaker, line.mode.value)
        assertEquals("The speaker is off.", told("action" to "speaker_off", line = line))
        assertEquals(AudioMode.Handset, line.mode.value)
    }

    @Test
    fun aSpeakerThatThePhoneRefusesIsNotSaidToBeOn() = runTest {
        val answer = told("action" to "speaker_on", line = FakeLineControl(AudioMode.Handset, refused = setOf(AudioMode.Speaker)))
        assertTrue(answer.startsWith("Not done: "), answer)
    }

    @Test
    fun aTypedCallHasNoMicToMuteAndItsSpeakerNeedsTheUsersTap() = runTest {
        val line = FakeLineControl(AudioMode.ChatOnly)
        assertContains(told("action" to "mute", line = line), "already off")
        assertContains(told("action" to "speaker_on", line = line), "tap Speaker")
        assertEquals(emptyList(), line.mutes)
        assertEquals(AudioMode.ChatOnly, line.mode.value)
    }

    @Test
    fun aCallIsRatedOnlyAfterItEnds() = runTest {
        assertContains(told("action" to "rate_call"), "only be rated after it ends")
    }

    @Test
    fun settingsThatLoseNothingChangeAtOnce() = runTest {
        val app = FakeAppControl(on = setOf(AppSwitch.HelpImprove, AppSwitch.RecallAlerts))
        told("action" to "set_setting", "setting" to "appearance", "value" to "dark", app = app)
        told("action" to "set_setting", "setting" to "recall_alerts", "value" to "off", app = app)
        told("action" to "set_setting", "setting" to "help_improve", "value" to "off", app = app)
        told("action" to "set_setting", "setting" to "remember", "value" to "on", app = app)
        assertEquals(
            listOf(
                SettingChange.Look(AppLook.Dark),
                SettingChange.Switched(AppSwitch.RecallAlerts, false),
                SettingChange.Switched(AppSwitch.HelpImprove, false),
                SettingChange.Switched(AppSwitch.Remembers, true),
            ),
            app.changes,
        )
    }

    @Test
    fun turningCarAlertsOffSaysThatAHotEngineNoLongerWarns() = runTest {
        val app = FakeAppControl(on = setOf(AppSwitch.CarAlerts))
        assertContains(told("action" to "set_setting", "setting" to "car_alerts", "value" to "off", app = app), "no longer warns the user of a new code or a hot engine")
        assertEquals(listOf<SettingChange>(SettingChange.Switched(AppSwitch.CarAlerts, false)), app.changes)
    }

    @Test
    fun ottoSwitchesHisVoiceAndSaysWhenHeAlreadySpeaksInIt() = runTest {
        val app = FakeAppControl()
        assertContains(told("action" to "set_setting", "setting" to "voice", "value" to "singaporean", app = app), "now speak in your Singaporean voice")
        assertContains(told("action" to "set_setting", "setting" to "voice", "value" to "singaporean", app = app), "already speak in your Singaporean voice")
        assertContains(told("action" to "set_setting", "setting" to "voice", "value" to "standard", app = app), "now speak in your American voice")
        assertEquals(listOf<SettingChange>(SettingChange.Voice(OttoVoice.Singaporean), SettingChange.Voice(OttoVoice.Standard)), app.changes)
    }

    @Test
    fun aVoiceThatTheAppDoesNotOfferIsNotChosen() = runTest {
        val app = FakeAppControl(voices = emptyList())
        assertContains(told("action" to "set_setting", "setting" to "voice", "value" to "singaporean", app = app), "only one voice")
        assertEquals(emptyList(), app.changes)
    }

    @Test
    fun aVoiceThatDidNotChangeIsNotSaidToHaveChanged() = runTest {
        val answer = told("action" to "set_setting", "setting" to "voice", "value" to "singaporean", app = FakeAppControl(settingsStick = false))
        assertTrue(answer.startsWith("Not done: "), answer)
    }

    @Test
    fun aSettingThatDidNotChangeIsNotSaidToHaveChanged() = runTest {
        val answer = told("action" to "set_setting", "setting" to "recall_alerts", "value" to "on", app = FakeAppControl(settingsStick = false))
        assertTrue(answer.startsWith("Not done: "), answer)
    }

    @Test
    fun argumentsThatFitNothingChangeNothingAndSayWhatIsMissing() = runTest {
        val app = FakeAppControl()
        val wrong = listOf(
            emptyArray(), arrayOf("action" to "sign_out"), arrayOf("action" to "open_screen"), arrayOf("action" to "open_screen", "screen" to "account"),
            arrayOf("action" to "set_setting"), arrayOf("action" to "set_setting", "setting" to "appearance", "value" to "on"),
            arrayOf("action" to "set_setting", "setting" to "remember", "value" to "dark"), arrayOf("action" to "set_setting", "setting" to "voice", "value" to "dark"),
        )
        wrong.forEach { arguments ->
            val told = told(*arguments, app = app)
            assertTrue(told.startsWith("Not done: "), "${arguments.toList()} $told")
        }
        assertEquals(emptyList(), app.asks)
        assertEquals(emptyList(), app.changes)
    }

    private val rememberOff = set("remember", "off")
    private val helpImproveOn = set("help_improve", "on")
    private val forget = control("action" to "forget_adapter")

    @Test
    fun turningOffWhatOttoRemembersAsksFirstAndRunsOnAPlainYes() = runTest {
        val app = FakeAppControl()
        val talk = Talk(this, rememberOff, okay, rememberOff, okay, app = app)
        talk.say("Stop remembering my calls.")
        assertEquals(emptyList(), app.changes)
        assertContains(talk.told().single(), "Nothing has changed yet")
        talk.say("Yes.")
        assertEquals(listOf<SettingChange>(SettingChange.Switched(AppSwitch.Remembers, false)), app.changes)
        assertEquals(listOf("control_app remember_off asked", "control_app remember_off done"), log)
    }

    @Test
    fun turningOnHelpImproveAsksFirstAndRunsOnAPlainYes() = runTest {
        val app = FakeAppControl(on = emptySet())
        val talk = Talk(this, helpImproveOn, okay, helpImproveOn, okay, app = app)
        talk.say("Turn on help improve Otto.")
        assertEquals(emptyList(), app.changes)
        assertContains(talk.told().single(), "Nothing has changed yet")
        talk.say("Yes, turn it on.")
        assertEquals(listOf<SettingChange>(SettingChange.Switched(AppSwitch.HelpImprove, true)), app.changes)
        assertEquals(listOf("control_app help_improve_on asked", "control_app help_improve_on done"), log)
    }

    @Test
    fun forgettingTheAdapterAsksFirstAndRunsOnAPlainYes() = runTest {
        val app = FakeAppControl()
        val talk = Talk(this, forget, okay, forget, okay, app = app)
        talk.say("Forget my adapter.")
        assertEquals(0, app.forgotten)
        assertContains(talk.told().single(), "OBDLink CX")
        talk.say("Yes, forget it.")
        assertEquals(1, app.forgotten)
        assertContains(talk.told().last(), "forgotten")
    }

    @Test
    fun anythingButAPlainYesOnTheVeryNextTurnDoesNeither() = runTest {
        listOf(listOf("Yes, but wait."), listOf("Forget it."), listOf("What does that do?", "Yes.")).forEach { turns ->
            listOf(rememberOff, helpImproveOn, forget).forEach { ask ->
                val app = FakeAppControl(on = setOf(AppSwitch.Remembers))
                val between = List(turns.size - 1) { okay }.toTypedArray()
                val talk = Talk(this, ask, okay, *between, ask, okay, app = app)
                talk.say("Do it.")
                turns.forEach { talk.say(it) }
                assertEquals(0, app.forgotten + app.changes.size, "$turns $ask")
            }
        }
    }

    @Test
    fun aYesToOneAskDoesNotRunTheOther() = runTest {
        val app = FakeAppControl()
        val talk = Talk(this, forget, okay, rememberOff, okay, app = app)
        talk.say("Forget my adapter.")
        talk.say("Yes.")
        assertEquals(0, app.forgotten + app.changes.size)
    }

    @Test
    fun aSecondCallInTheSameTurnDoesNotCountAsAYes() = runTest {
        val app = FakeAppControl()
        Talk(this, forget, forget, okay, app = app).say("Yes, forget my adapter.")
        assertEquals(0, app.forgotten)
    }

    @Test
    fun aBargeInDuringTheAskVoidsIt() = runTest {
        val app = FakeAppControl()
        val talk = Talk(this, forget, okay, forget, okay, app = app)
        talk.say("Forget my adapter.")
        talk.otto.interrupted()
        talk.say("Yes.")
        assertEquals(0, app.forgotten)
        assertEquals(listOf("control_app forget_adapter asked", "control_app forget_adapter voided", "control_app forget_adapter asked"), log)
    }

    @Test
    fun thereIsNothingToAskWhenItIsAlreadySo() = runTest {
        assertContains(told("action" to "forget_adapter", app = FakeAppControl(held = null)), "no adapter")
        assertContains(told("action" to "set_setting", "setting" to "remember", "value" to "off", app = FakeAppControl(on = emptySet())), "already off")
        assertEquals(emptyList(), log)
    }

    @Test
    fun theToolOffersNoWayToSignInOrOutOrDeleteData() {
        val offered = AppControlArguments.parameters.map { it.type }.filterIsInstance<ParameterType.OneOf>().flatMap { it.values }
        assertEquals(emptyList(), offered.filter { "sign" in it || "delete" in it || "account" in it })
        assertEquals((AskedScreen.entries.map { it.wire } + AskedCarScreen.entries.map { it.wire }).toSet(), (AppControlArguments.parameters.single { it.name == "screen" }.type as ParameterType.OneOf).values.toSet())
    }
}
