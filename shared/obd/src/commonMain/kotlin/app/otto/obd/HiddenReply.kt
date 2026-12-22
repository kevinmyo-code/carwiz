package app.otto.obd

enum class HiddenReply(internal val what: String) {
    Vin("VIN reply"),
    Odometer("odometer reply"),
    SinceCleared("since-cleared reply"),
    OutsideAir("outside air reply"),
}

internal fun shown(text: String, hides: HiddenReply?): String =
    hides?.let { "${it.what} hidden, ${text.length} characters" } ?: visible(text)
