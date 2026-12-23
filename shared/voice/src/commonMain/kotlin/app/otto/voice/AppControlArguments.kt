package app.otto.voice

internal enum class ControlAction(val wire: String) {
    OpenScreen("open_screen"),
    TakePhoto("take_photo"),
    ChoosePhoto("choose_photo"),
    ShowChat("show_chat"),
    Mute("mute"),
    SpeakerOn("speaker_on"),
    SpeakerOff("speaker_off"),
    HangUp("hang_up"),
    FindAdapter("find_adapter"),
    ForgetAdapter("forget_adapter"),
    SetSetting("set_setting"),
    RateCall("rate_call"),
}

internal sealed interface NamedScreen {
    data class OfApp(val screen: AskedScreen) : NamedScreen

    data class OfCar(val screen: AskedCarScreen) : NamedScreen
}

internal object AppControlArguments {
    private const val ACTION = "action"
    private const val SCREEN = "screen"
    private const val SETTING = "setting"
    private const val VALUE = "value"
    private const val APPEARANCE = "appearance"
    private const val VOICE = "voice"
    private const val ON = "on"
    private const val OFF = "off"

    val parameters: List<ToolParameter> = listOf(
        ToolParameter(ACTION, ParameterType.OneOf(ControlAction.entries.map { it.wire }), "hang_up only when the user asks to end the call. find_adapter lists the adapters nearby."),
        ToolParameter(SCREEN, ParameterType.OneOf(AskedScreen.entries.map { it.wire } + AskedCarScreen.entries.map { it.wire }), "For open_screen. home shows the user's cars, their garage. own_tests is what the car's own tests found.", required = false),
        ToolParameter(SETTING, ParameterType.OneOf(listOf(APPEARANCE, VOICE) + AppSwitch.entries.map { it.wire }), "For set_setting. remember is whether you keep notes from calls.", required = false),
        ToolParameter(VALUE, ParameterType.OneOf(listOf(ON, OFF) + AppLook.entries.map { it.wire } + OttoVoice.entries.map { it.key }), "For set_setting: on or off, the look for appearance, or your own voice for voice. standard is your American voice.", required = false),
    )

    fun action(arguments: Map<String, String>): ControlAction? = ControlAction.entries.firstOrNull { it.wire == arguments[ACTION] }

    fun screen(arguments: Map<String, String>): NamedScreen? {
        val name = arguments[SCREEN]
        return AskedScreen.entries.firstOrNull { it.wire == name }?.let(NamedScreen::OfApp)
            ?: AskedCarScreen.entries.firstOrNull { it.wire == name }?.let(NamedScreen::OfCar)
    }

    fun change(arguments: Map<String, String>): SettingChange? {
        val value = arguments[VALUE]
        if (arguments[SETTING] == APPEARANCE) return AppLook.entries.firstOrNull { it.wire == value }?.let(SettingChange::Look)
        if (arguments[SETTING] == VOICE) return value?.let(OttoVoice::ofKey)?.let(SettingChange::Voice)
        val switch = AppSwitch.entries.firstOrNull { it.wire == arguments[SETTING] } ?: return null
        return when (value) {
            ON -> SettingChange.Switched(switch, on = true)
            OFF -> SettingChange.Switched(switch, on = false)
            else -> null
        }
    }
}
