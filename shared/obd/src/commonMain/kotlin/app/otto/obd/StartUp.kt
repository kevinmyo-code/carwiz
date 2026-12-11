package app.otto.obd

enum class AdapterSetting(internal val command: String) {
    EchoOff("ATE0"),
    LinefeedsOff("ATL0"),
    SpacesOff("ATS0"),
    HeadersOff("ATH0"),
    AutomaticProtocol("ATSP0"),
    LongerCarWait("ATST96"),
}

enum class SettingReply { Accepted, Rejected, Unclear }

data class AdapterProfile(
    val identity: String?,
    val stnIdentity: String?,
    val replies: Map<AdapterSetting, SettingReply>,
) {
    val isStn: Boolean get() = stnIdentity != null
    val accepted: Set<AdapterSetting> get() = settings(SettingReply.Accepted)
    val rejected: Set<AdapterSetting> get() = settings(SettingReply.Rejected)

    private fun settings(reply: SettingReply) = replies.filterValues { it == reply }.keys
}

enum class ObdProtocol(internal val number: Char, val isCan: Boolean) {
    SaeJ1850Pwm('1', false),
    SaeJ1850Vpw('2', false),
    Iso9141('3', false),
    Kwp2000SlowInit('4', false),
    Kwp2000FastInit('5', false),
    Can11Bit500k('6', true),
    Can29Bit500k('7', true),
    Can11Bit250k('8', true),
    Can29Bit250k('9', true),
    SaeJ1939('A', true),
    UserCan1('B', true),
    UserCan2('C', true),
    ;

    internal companion object {
        fun of(describedNumber: String?): ObdProtocol? =
            describedNumber?.lastOrNull()?.uppercaseChar()?.let { last -> entries.firstOrNull { it.number == last } }
    }
}

sealed interface StartUp {
    data object AdapterSilent : StartUp
    data class NoCar(val profile: AdapterProfile, val reason: Reading.NotRead) : StartUp
    data class Ready(val profile: AdapterProfile, val car: Car) : StartUp
}

suspend fun Elm327.startUp(known: AdapterProfile? = null): StartUp {
    if (send("ATZ", Elm327.RESET_REPLY) == null) {
        log("adapter silent")
        return StartUp.AdapterSilent
    }
    val replies = AdapterSetting.entries.associateWith { setting ->
        if (known?.replies?.get(setting) == SettingReply.Rejected) {
            log("skip ${setting.command}, rejected before")
            SettingReply.Rejected
        } else {
            send(setting.command, Elm327.AT_REPLY).settingReply()
        }
    }
    val profile = AdapterProfile(
        identity = send("ATI", Elm327.AT_REPLY).text(),
        stnIdentity = send("STI", Elm327.AT_REPLY).text()?.takeIf { it.startsWith("STN", ignoreCase = true) },
        replies = replies,
    )
    log("profile identity=${profile.identity} stn=${profile.stnIdentity} accepted=${profile.accepted.joinToString(",")}")
    return when (val probe = request(listOf(0x01, 0x00), Elm327.FIRST_OBD_REPLY)) {
        is Reading.Read -> {
            val protocol = ObdProtocol.of(send("ATDPN", Elm327.AT_REPLY).text())
            log("protocol $protocol")
            StartUp.Ready(profile, Car(this, protocol))
        }
        is Reading.NotRead -> {
            log("no car: $probe")
            StartUp.NoCar(profile, probe)
        }
    }
}

private fun List<String>?.settingReply(): SettingReply = when {
    isOk() -> SettingReply.Accepted
    this != null && "?" in this -> SettingReply.Rejected
    else -> SettingReply.Unclear
}
