package app.otto.voice

class FakeAppControl(
    private val screen: ScreenAnswer = ScreenAnswer.Done,
    on: Set<AppSwitch> = setOf(AppSwitch.Remembers),
    private var held: String? = "OBDLink CX",
    private val settingsStick: Boolean = true,
    private val voices: List<OttoVoice> = OttoVoice.entries,
) : AppControl {
    val asks = mutableListOf<ScreenAsk>()
    val changes = mutableListOf<SettingChange>()
    var forgotten = 0
        private set
    private var speaksAs = OttoVoice.Standard
    private val switchedOn = on.toMutableSet()

    override suspend fun onScreen(ask: ScreenAsk): ScreenAnswer = screen.also { asks += ask }

    override suspend fun change(change: SettingChange) {
        changes += change
        if (!settingsStick) return
        when (change) {
            is SettingChange.Look -> Unit
            is SettingChange.Voice -> speaksAs = change.voice
            is SettingChange.Switched -> if (change.on) switchedOn += change.switch else switchedOn -= change.switch
        }
    }

    override fun isOn(switch: AppSwitch): Boolean = switch in switchedOn

    override fun voice(): OttoVoice = speaksAs

    override fun offeredVoices(): List<OttoVoice> = voices

    override fun heldAdapter(): String? = held

    override suspend fun forgetAdapter() {
        forgotten++
        held = null
    }
}
