package app.otto.voice

data class AdapterPick(val name: String, val dollars: Int, val note: String, val listing: String) {
    val spoken: String get() = "the $name, about $dollars US dollars on Amazon"
}

object AdapterPicks {
    const val PRICES_READ = "December 2026"

    const val LISTING_WORDS = "Bluetooth 4.0 or works with iPhone"

    const val CLONES =
        "Cheap ELM327 clones are not recommended, but they work, with limits: they are slower and less reliable, and they " +
            "may miss some data."

    val proposed = listOf(
        AdapterPick("OBDLink CX", 80, "can stay plugged in for weeks", "https://www.amazon.com/dp/B08NFLL3NT"),
        AdapterPick("Veepeak OBDCheck BLE Plus", 40, "is better unplugged if the car sits for a week", "https://www.amazon.com/dp/B076XVQMVS"),
    )

    val spoken: String get() = proposed.joinToString("; and ") { it.spoken }

    val differences: String get() = proposed.joinToString(", and ") { "the ${it.name} ${it.note}" }
}
