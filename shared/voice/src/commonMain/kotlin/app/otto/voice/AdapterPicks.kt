package app.otto.voice

data class AdapterPick(val name: String, val price: String, val from: String, val note: String) {
    val spoken: String get() = "the $name, $price from $from"
}

object AdapterPicks {
    const val PRICES_READ = "December 2026"

    const val LISTING_WORDS = "\"Bluetooth 4.0\" or \"BLE\", or \"works with iPhone\""

    const val CLONES =
        "Cheap ELM327 clones are not recommended, but they work, with limits: they are slower and less reliable, and they " +
            "may miss some data. A cheap one only works with me if its listing says $LISTING_WORDS. One that pairs with " +
            "a PIN like 1234 won't connect."

    val proposed = listOf(
        AdapterPick("OBDLink CX", "about 80 US dollars", "obdlink.com", "can stay plugged in for weeks"),
        AdapterPick("Veepeak OBDCheck BLE Plus", "about 40 US dollars", "veepeak.com", "is better unplugged if the car sits for a week"),
    )

    val spoken: String get() = proposed.joinToString("; and ") { it.spoken }

    val differences: String get() = proposed.joinToString(", and ") { "the ${it.name} ${it.note}" }
}
