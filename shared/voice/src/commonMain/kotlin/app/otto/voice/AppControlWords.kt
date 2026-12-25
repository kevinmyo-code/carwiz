package app.otto.voice

internal object AppControlWords {
    private const val CALL_AGAIN = "Call this again only if they say yes on their next turn."
    const val GOODBYE = "Okay, bye for now."
    const val HANGING_UP = "(the call ends once the user has heard the goodbye below, unless they speak first)"
    const val NO_ACTION = "Not done: action must be one of the listed actions."
    const val NO_SCREEN = "Not done: screen must be one of the listed screens."
    const val NO_SETTING = "Not done: send a setting, with on or off, with light, dark, or system for appearance, or with standard or singaporean for voice."
    const val NO_CAR = "Not done: there is no car in the garage yet. The add_car screen adds one."
    const val GUEST_CAR = "Not done: this call is about a car that is not in the garage, so it has no screens."
    const val NOT_ON_SCREEN = "Not done: the app is not open on the phone's screen, so nothing was shown. The user has to open it first."
    const val COVERED = "Not done: another page on the phone is waiting for the user's answer. Nothing else opens until they close it."
    const val NOTHING_TO_SHOW = "Not done: that page has nothing to show yet, such as a scan to share before the first scan."
    const val NO_APP_FOR_IT = "Not done: this phone has no app that can do that."
    const val CAMERA_OPENING = "The camera is opening. The user takes the photo, and it comes to you on this call. The phone may first ask to allow the camera."
    const val PHOTOS_OPENING = "The phone's photos are opening. The user picks the photo, and it comes to you on this call."
    const val CHAT_OPEN = "The chat is open on the call screen."
    const val LOOKING_FOR_ADAPTER = "The adapter screen is open and looks for adapters nearby. The user taps their adapter there. The phone may first ask to allow Bluetooth."
    const val MUTED = "The mic is muted, so you cannot hear the user. Tell them to tap Mute on the call screen to turn it back on."
    const val MIC_ALREADY_OFF = "The mic is already off, because this call is typed."
    const val NO_SPEAKER_IN_CHAT = "Not done: this call is typed, so it has no sound. The user can tap Speaker on the call screen to talk."
    const val SPEAKER_REFUSED = "Not done: the phone did not switch the sound."
    const val NO_ADAPTER = "Not done: no adapter is saved, so there is none to forget."
    const val VOICE_NOT_OFFERED = "Not done: this version of the app has only one voice."
    const val SETTING_STUCK = "Not done: the setting did not change."
    const val REMEMBER_OFF_ASK = "Nothing has changed yet. Tell the user that you would stop using your notes from past calls and take no new ones, " +
        "and that calls you have no notes from yet stay without. Then ask if they want that. $CALL_AGAIN"
    const val HELP_IMPROVE_ON_ASK = "Nothing has changed yet. Tell the user that the text of later calls, car and repair data, and logs would go to the app's server " +
        "to improve it, and that they can turn it off at any time. Then ask if they want that. $CALL_AGAIN"
    const val RATE_AFTER = "Not done: a call can only be rated after it ends. The home screen may then ask how it went, and the user taps the answer there."

    fun opened(screen: AskedScreen): String = opened(screen.wire)

    fun opened(screen: AskedCarScreen): String = when (screen) {
        AskedCarScreen.ShareScan, AskedCarScreen.ShareLogbook -> "The share page is open on the phone. Nothing is shared until the user taps Share and picks where it goes."
        AskedCarScreen.Car, AskedCarScreen.Codes, AskedCarScreen.LiveData, AskedCarScreen.DriveHistory, AskedCarScreen.HealthHistory, AskedCarScreen.Maintenance,
        AskedCarScreen.Logbook, AskedCarScreen.ServiceIntervals, AskedCarScreen.RepairGuides, AskedCarScreen.CarDetails, AskedCarScreen.Recalls,
        AskedCarScreen.OwnTests, AskedCarScreen.LeakCheck,
        -> opened(screen.wire)
    }

    fun speaker(on: Boolean): String = "The speaker is ${word(on)}."

    fun forgetAsk(adapter: String): String =
        "Nothing has changed yet. Tell the user that the app would disconnect from $adapter and no longer connect to it by itself, and ask if they want that. $CALL_AGAIN"

    fun forgot(adapter: String): String = "$adapter is forgotten. The user can find it again on the adapter screen."

    fun look(look: AppLook): String = when (look) {
        AppLook.System -> "The app now follows the phone's light or dark look."
        AppLook.Dark -> "The app is now dark."
        AppLook.Light -> "The app is now light."
    }

    fun voice(voice: OttoVoice): String = "You now speak in your ${named(voice)} voice, from your next words on. The app keeps it for later calls."

    fun alreadyIn(voice: OttoVoice): String = "Nothing changed: you already speak in your ${named(voice)} voice."

    fun alreadySo(change: SettingChange.Switched): String = "Nothing changed: that setting is already ${word(change.on)}."

    fun switched(change: SettingChange.Switched): String = when (change.switch) {
        AppSwitch.RecallAlerts -> if (change.on) "Recall alerts are on. They show only if the phone allows the app's notifications." else "Recall alerts are off."
        AppSwitch.CarAlerts ->
            if (change.on) "Car alerts are on. They show only if the phone allows the app's notifications."
            else "Car alerts are off. The app no longer warns the user of a new code or a hot engine while they drive. Tell them that."
        AppSwitch.HelpImprove ->
            if (change.on) "That setting is on. Call transcripts, car and repair data, and logs go to the app's server to improve it from now on, but not the transcript of this call."
            else "That setting is off. No more transcripts, data, or logs are sent to improve the app, and this call's are not either. What was sent before stays until the user deletes it in settings."
        AppSwitch.Remembers -> if (change.on) "Remembering is on. You keep notes from this call and later ones." else "Remembering is off. The notes you had are kept but not used."
    }

    private fun named(voice: OttoVoice): String = when (voice) {
        OttoVoice.Standard -> "American"
        OttoVoice.Singaporean -> "Singaporean"
    }

    private fun opened(wire: String): String = "The ${wire.replace('_', ' ')} screen is open on the phone, and this call goes on."

    private fun word(on: Boolean): String = if (on) "on" else "off"
}
