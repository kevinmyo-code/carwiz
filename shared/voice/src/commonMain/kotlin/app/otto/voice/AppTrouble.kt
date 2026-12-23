package app.otto.voice

enum class AppTrouble(val wire: String, val shows: Set<CheckupFact>) {
    AdapterDrops("adapter_drops", setOf(CheckupFact.Link, CheckupFact.Drops, CheckupFact.Bluetooth, CheckupFact.Battery)),
    NoCarData("no_car_data", setOf(CheckupFact.Link, CheckupFact.CarData)),
    Notifications("notifications", setOf(CheckupFact.Notifications)),
    CallAudio("call_audio", setOf(CheckupFact.Microphone)),
    AppVersion("app_version", setOf(CheckupFact.App, CheckupFact.Update)),
    SavedData("saved_data", emptySet()),
    AccountSync("account_sync", emptySet()),
    SomethingElse("something_else", setOf(CheckupFact.App, CheckupFact.Update, CheckupFact.Link, CheckupFact.Bluetooth, CheckupFact.Notifications, CheckupFact.Microphone)),
    ;

    companion object {
        fun heard(said: String?): AppTrouble = entries.firstOrNull { it.wire == said } ?: SomethingElse
    }
}

enum class CheckupFact { App, Update, Link, Drops, CarData, Bluetooth, Battery, Notifications, Microphone }
