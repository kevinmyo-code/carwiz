package app.otto.voice

object HelpSheet {
    fun lines(trouble: AppTrouble, phone: PhoneKind): List<String> = with(help(trouble)) {
        both + when (phone) {
            PhoneKind.Android -> android
            PhoneKind.Iphone -> iphone
        }
    }

    private data class Help(val both: List<String>, val android: List<String> = emptyList(), val iphone: List<String> = emptyList())

    private fun help(trouble: AppTrouble): Help = when (trouble) {
        AppTrouble.AdapterDrops -> Help(
            both = listOf(
                "Push the adapter firmly into the port. If it stopped answering, unplug it, wait a few seconds, and plug it back in.",
                "Close other car apps. Another app that uses the adapter can block it.",
                "After a drop the app tries to reconnect by itself. To search by hand, open \"OBD adapter\" from the adapter light on the home screen and tap \"Find adapters\".",
            ),
            android = listOf("If battery use is restricted, Android can stop the link in the background. Allow background use for this app in the phone's battery settings."),
            iphone = listOf("Swiping the app away in the app switcher ends the link until the app is opened again."),
        )
        AppTrouble.NoCarData -> Help(
            both = listOf(
                "The adapter can connect while the car stays silent. Turn the ignition on. The engine can stay off.",
                "Then tap \"Scan codes\" on the home screen to read the car again.",
                "Not every car reports every live value.",
            ),
        )
        AppTrouble.Notifications -> Help(
            both = listOf(
                "Car alerts come only while the app is connected to the adapter.",
                "Recall notices have their own switch, \"Recall alerts\", in \"Settings\".",
            ),
            android = listOf("If notifications are off, turn them on for this app in the phone's settings. \"Car alerts\" and \"Recall alerts\" can each be off there too."),
            iphone = listOf("If notifications are off, turn them on for this app in the iPhone's Settings."),
        )
        AppTrouble.CallAudio -> Help(
            both = listOf(
                "If the user cannot be heard, check that \"Mute\" is off on the call screen.",
                "With a Bluetooth headset or car connected, the call sound goes there. \"Speaker\" moves it to the phone.",
                "If another app took the sound, the call screen says \"Tap Speaker to resume\".",
            ),
            android = listOf("If the microphone is not allowed, tap \"Speaker\". If Android does not ask, allow it in the app settings, then call again."),
            iphone = listOf("If the microphone is not allowed, allow it for this app in the iPhone's Settings, then tap \"Speaker\"."),
        )
        AppTrouble.AppVersion -> Help(
            both = listOf("When an update is ready, the app shows an \"Update\" button as it opens, never during a call or a drive. After \"Not now\" it does not ask about that update again."),
            android = listOf("An update that was put off is on the app's page in Google Play."),
            iphone = listOf("An update that was put off is in the App Store or TestFlight, wherever the app came from."),
        )
        AppTrouble.SavedData -> Help(
            both = listOf(
                "The home screen shows the picked car, and the names at its top switch cars. A car's service entries are in its \"Logbook\". Calls are in \"Past calls\", in \"Settings\".",
                "Past calls stay on the phone they were made on. Cars, logbook entries, and call notes reach another phone only when both are signed in to the same account.",
                "Notes from calls open from \"Settings\". None are taken while \"Remember between calls\" is off.",
            ),
        )
        AppTrouble.AccountSync -> Help(
            both = listOf(
                "You cannot see the account or its sync from this call. \"Settings\" shows both under \"Account\", so ask what it says there.",
                "Sync waits during a call and goes on after it. If it fails, it tries again by itself.",
                "Sign-in may not be switched on yet. If it keeps failing, that can be why. The cars and notes stay on this phone.",
                "If the cars here came from another account, \"Add them to this account\" shows there.",
            ),
            android = listOf("Sign in with \"Continue with Google\". This phone has no Apple sign-in."),
            iphone = listOf("Sign in with Apple or \"Continue with Google\". Those are two separate accounts, so use the same one on each phone."),
        )
        AppTrouble.SomethingElse -> Help(
            both = listOf(
                "After the call, close the app fully and open it again.",
                "\"Report an issue\", in \"Settings\", also sends the team a report, typed or by voice.",
            ),
        )
    }
}
