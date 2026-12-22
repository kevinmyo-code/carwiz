package app.otto.voice

class FakeAppControl(
    private val screen: ScreenAnswer = ScreenAnswer.Done,
    on: Set<AppSwitch> = setOf(AppSwitch.Remembers),
    private var held: String? = "OBDLink CX",
    private val settingsStick: Boolean = true,
) : AppControl {
    val asks = mutableListOf<ScreenAsk>()
    val changes = mutableListOf<SettingChange>()
    var forgotten = 0
        private set
    private val switchedOn = on.toMutableSet()

    override suspend fun onScreen(ask: ScreenAsk): ScreenAnswer = screen.also { asks += ask }

    override suspend fun change(change: SettingChange) {
        changes += change
        if (change is SettingChange.Switched && settingsStick) if (change.on) switchedOn += change.switch else switchedOn -= change.switch
    }

    override fun isOn(switch: AppSwitch): Boolean = switch in switchedOn

    override fun heldAdapter(): String? = held

    override suspend fun forgetAdapter() {
        forgotten++
        held = null
    }
}
