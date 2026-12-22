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
    val accepted: Set<AdapterSetting> get() = replies.filterValues { it == SettingReply.Accepted }.keys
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

internal suspend fun Elm327.setUp(known: AdapterProfile?): AdapterProfile? {
    if (send("ATZ", Elm327.RESET_REPLY) == null) {
        log("adapter silent")
        return null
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
        identity = askIdentity().text(),
        stnIdentity = send("STI", Elm327.AT_REPLY).text()?.takeIf { it.startsWith("STN", ignoreCase = true) },
        replies = replies,
    )
    log("profile identity=${profile.identity} stn=${profile.stnIdentity} accepted=${profile.accepted.joinToString(",")}")
    return profile
}

internal const val ASK_IDENTITY = "ATI"

internal suspend fun Elm327.askIdentity(): List<String>? = send(ASK_IDENTITY, Elm327.AT_REPLY)

internal suspend fun Elm327.findCar(): Reading<Car> = when (val probe = request(Elm327.CAR_PROBE, Elm327.FIRST_OBD_REPLY)) {
    is Reading.Read -> Reading.Read(carOnItsProtocol())
    is Reading.NotRead -> {
        log("no car: $probe")
        probe
    }
}

internal suspend fun Elm327.carOnItsProtocol(): Car {
    val protocol = ObdProtocol.of(send("ATDPN", Elm327.AT_REPLY).text())
    log("protocol $protocol")
    return Car(this, protocol)
}

internal suspend fun Elm327.answersOnUds(): Boolean {
    val answered = UDS_PROTOCOLS.firstOrNull { protocol ->
        send("ATTP${protocol.number}", Elm327.AT_REPLY).isOk() &&
            exchange(Elm327.UDS_CAR_PROBE, Elm327.OBD_REPLY) is Reading.Read
    }
    if (answered == null) send(AdapterSetting.AutomaticProtocol.command, Elm327.AT_REPLY)
    log(answered?.let { "car answers OBD on UDS on $it" } ?: "no car on OBD on UDS")
    return answered != null
}

private val UDS_PROTOCOLS = listOf(ObdProtocol.Can11Bit500k, ObdProtocol.Can29Bit500k)

private fun List<String>?.settingReply(): SettingReply = when {
    isOk() -> SettingReply.Accepted
    this != null && "?" in this -> SettingReply.Rejected
    else -> SettingReply.Unclear
}
