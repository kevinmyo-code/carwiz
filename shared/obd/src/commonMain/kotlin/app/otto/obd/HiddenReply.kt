package app.otto.obd

enum class HiddenReply(internal val what: String) {
    Vin("VIN reply"),
}

internal fun shown(text: String, hides: HiddenReply?): String =
    hides?.let { "${it.what} hidden, ${text.length} characters" } ?: visible(text)
