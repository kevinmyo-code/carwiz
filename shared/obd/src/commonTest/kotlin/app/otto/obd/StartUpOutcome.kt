package app.otto.obd

sealed interface StartUp {
    data object AdapterSilent : StartUp
    data class NoCar(val profile: AdapterProfile, val reason: Reading.NotRead) : StartUp
    data class NewStandard(val profile: AdapterProfile) : StartUp
    data class Ready(val profile: AdapterProfile, val car: Car) : StartUp
}

suspend fun Elm327.startUp(known: AdapterProfile? = null): StartUp {
    val profile = setUp(known) ?: return StartUp.AdapterSilent
    return when (val found = findCar()) {
        is Reading.Read -> StartUp.Ready(profile, found.value)
        is Reading.NotRead -> if (answersOnUds()) StartUp.NewStandard(profile) else StartUp.NoCar(profile, found)
    }
}

val AdapterProfile.isStn: Boolean get() = stnIdentity != null

val AdapterProfile.rejected: Set<AdapterSetting> get() = replies.filterValues { it == SettingReply.Rejected }.keys
