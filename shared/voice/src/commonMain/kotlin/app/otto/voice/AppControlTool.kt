package app.otto.voice

class AppControlTool(
    private val app: AppControl,
    private val line: LineControl,
    private val hangUp: CallHangUp,
    private val tools: CarTools,
    private val log: VoiceLog,
) {
    private sealed interface Step {
        val name: String
        val yes: PlainYes

        data class ForgetAdapter(val adapter: String) : Step {
            override val name get() = "forget_adapter"
            override val yes get() = PlainYes.ForgetAdapter
        }

        data object StopRemembering : Step {
            override val name get() = "remember_off"
            override val yes get() = PlainYes.StopRemembering
        }

        data object HelpImprove : Step {
            override val name get() = "help_improve_on"
            override val yes get() = PlainYes.HelpImprove
        }
    }

    private data class Asking(val step: Step, val ask: String)

    private val questions = OpenQuestions<Step>()

    suspend fun answer(arguments: Map<String, String>, turn: Int, userSaid: String?): ToolOutcome {
        val action = AppControlArguments.action(arguments) ?: return ToolOutcome.Told(AppControlWords.NO_ACTION)
        if (action == ControlAction.HangUp) return ToolOutcome.HangUp
        return ToolOutcome.Told(
            when (action) {
                ControlAction.OpenScreen -> open(arguments)
                ControlAction.TakePhoto -> onScreen(ScreenAsk.TakePhoto, AppControlWords.CAMERA_OPENING)
                ControlAction.ChoosePhoto -> onScreen(ScreenAsk.ChoosePhoto, AppControlWords.PHOTOS_OPENING)
                ControlAction.ShowChat -> onScreen(ScreenAsk.ShowChat, AppControlWords.CHAT_OPEN)
                ControlAction.FindAdapter -> onScreen(ScreenAsk.FindAdapter, AppControlWords.LOOKING_FOR_ADAPTER)
                ControlAction.Mute -> mute()
                ControlAction.SpeakerOn -> speaker(AudioMode.Speaker)
                ControlAction.SpeakerOff -> speaker(AudioMode.Handset)
                ControlAction.ForgetAdapter -> forgetAdapter(turn, userSaid)
                ControlAction.SetSetting -> set(arguments, turn, userSaid)
                ControlAction.RateCall -> AppControlWords.RATE_AFTER
            },
        )
    }

    fun userTurn() = hangUp.callOff()

    fun goodbyeSaid() = hangUp.ask()

    fun interrupted() = questions.voided().forEach { log.write("control_app ${it.name} voided") }

    private suspend fun open(arguments: Map<String, String>): String = when (val screen = AppControlArguments.screen(arguments)) {
        null -> AppControlWords.NO_SCREEN
        is NamedScreen.OfApp -> onScreen(ScreenAsk.Open(screen.screen), AppControlWords.opened(screen.screen))
        is NamedScreen.OfCar -> when (val car = tools.car()) {
            CarSnapshot.NoCar -> AppControlWords.NO_CAR
            is CarSnapshot.Guest -> AppControlWords.GUEST_CAR
            is CarSnapshot.NotScanned -> open(AskedCarPage(car.id, screen.screen))
            is CarSnapshot.Scanned -> open(AskedCarPage(car.id, screen.screen))
        }
    }

    private suspend fun open(page: AskedCarPage): String = onScreen(ScreenAsk.Open(page), AppControlWords.opened(page.screen))

    private suspend fun onScreen(ask: ScreenAsk, done: String): String = when (app.onScreen(ask)) {
        ScreenAnswer.Done -> done
        ScreenAnswer.NotOnScreen -> AppControlWords.NOT_ON_SCREEN
        ScreenAnswer.Covered -> AppControlWords.COVERED
        ScreenAnswer.NothingToShow -> AppControlWords.NOTHING_TO_SHOW
        ScreenAnswer.NoAppForIt -> AppControlWords.NO_APP_FOR_IT
    }

    private fun mute(): String {
        if (!line.mode.value.spoken) return AppControlWords.MIC_ALREADY_OFF
        line.mute(true)
        return AppControlWords.MUTED
    }

    private fun speaker(way: AudioMode): String {
        if (!line.mode.value.spoken) return AppControlWords.NO_SPEAKER_IN_CHAT
        line.switchTo(way)
        return if (line.mode.value == way) AppControlWords.speaker(on = way == AudioMode.Speaker) else AppControlWords.SPEAKER_REFUSED
    }

    private suspend fun forgetAdapter(turn: Int, userSaid: String?): String {
        val step = Step.ForgetAdapter(app.heldAdapter() ?: return AppControlWords.NO_ADAPTER)
        if (!agreed(step, turn, userSaid)) return AppControlWords.forgetAsk(step.adapter)
        app.forgetAdapter()
        return AppControlWords.forgot(step.adapter)
    }

    private suspend fun set(arguments: Map<String, String>, turn: Int, userSaid: String?): String = when (val change = AppControlArguments.change(arguments)) {
        null -> AppControlWords.NO_SETTING
        is SettingChange.Look -> {
            app.change(change)
            AppControlWords.look(change.look)
        }
        is SettingChange.Voice -> speakAs(change)
        is SettingChange.Switched -> switch(change, turn, userSaid)
    }

    private suspend fun speakAs(change: SettingChange.Voice): String {
        if (change.voice !in app.offeredVoices()) return AppControlWords.VOICE_NOT_OFFERED
        if (change.voice == app.voice()) return AppControlWords.alreadyIn(change.voice)
        app.change(change)
        return if (app.voice() == change.voice) AppControlWords.voice(change.voice) else AppControlWords.SETTING_STUCK
    }

    private suspend fun switch(change: SettingChange.Switched, turn: Int, userSaid: String?): String {
        if (app.isOn(change.switch) == change.on) return AppControlWords.alreadySo(change)
        val asking = ASKED_FIRST[change]
        if (asking != null && !agreed(asking.step, turn, userSaid)) return asking.ask
        app.change(change)
        return if (app.isOn(change.switch) == change.on) AppControlWords.switched(change) else AppControlWords.SETTING_STUCK
    }

    private fun agreed(step: Step, turn: Int, userSaid: String?): Boolean {
        val yes = questions.agreed(step, turn, step.yes.heard(userSaid))
        log.write("control_app ${step.name} ${if (yes) "done" else "asked"}")
        return yes
    }

    private companion object {
        val ASKED_FIRST = mapOf(
            SettingChange.Switched(AppSwitch.Remembers, on = false) to Asking(Step.StopRemembering, AppControlWords.REMEMBER_OFF_ASK),
            SettingChange.Switched(AppSwitch.HelpImprove, on = true) to Asking(Step.HelpImprove, AppControlWords.HELP_IMPROVE_ON_ASK),
        )
    }
}
