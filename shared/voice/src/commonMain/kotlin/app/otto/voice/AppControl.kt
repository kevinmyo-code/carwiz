package app.otto.voice

interface AppControl {
    suspend fun onScreen(ask: ScreenAsk): ScreenAnswer

    suspend fun change(change: SettingChange)

    fun isOn(switch: AppSwitch): Boolean

    fun voice(): OttoVoice

    fun offeredVoices(): List<OttoVoice>

    fun heldAdapter(): String?

    suspend fun forgetAdapter()
}

sealed interface ScreenAsk {
    data class Open(val page: AskedPage) : ScreenAsk

    data object TakePhoto : ScreenAsk

    data object ChoosePhoto : ScreenAsk

    data object ShowChat : ScreenAsk

    data object FindAdapter : ScreenAsk
}

enum class ScreenAnswer { Done, NotOnScreen, Covered, NothingToShow, NoAppForIt }

sealed interface SettingChange {
    data class Look(val look: AppLook) : SettingChange

    data class Voice(val voice: OttoVoice) : SettingChange

    data class Switched(val switch: AppSwitch, val on: Boolean) : SettingChange
}

enum class AppLook(val wire: String) { System("system"), Dark("dark"), Light("light") }

enum class AppSwitch(val wire: String) { RecallAlerts("recall_alerts"), CarAlerts("car_alerts"), HelpImprove("help_improve"), Remembers("remember") }
