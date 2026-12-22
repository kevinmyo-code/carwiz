package app.otto.garage

import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork

enum class CarPart(val items: Set<ServiceItem>, internal val phrases: Set<String>) {
    Tire(
        setOf(ServiceItem.TireRotation, ServiceItem.BrakePads),
        setOf("tire", "tyre", "wheel", "alignment", "tpms", "brake", "rotor", "caliper"),
    ),
    Hood(
        setOf(ServiceItem.OilChange),
        setOf(
            "hood", "oil", "battery", "batteries", "air filter", "spark plug", "coolant", "antifreeze", "radiator", "thermostat",
            "water pump", "alternator", "belt", "distributor", "cap and rotor",
        ),
    ),
    Windshield(emptySet(), setOf("windshield", "windscreen", "wiper", "washer fluid")),
    Headlight(emptySet(), setOf("headlight", "head light", "headlamp", "low beam", "high beam")),
    TailLight(emptySet(), setOf("tail light", "taillight", "tail lamp", "brake light", "brake lamp", "stop light")),
    ;

    fun holds(entry: ServiceEntry): Boolean = when (val work = entry.work) {
        is ServiceWork.Listed -> work.item in items
        is ServiceWork.Described -> this in partsNamedIn(work.text)
    }
}

private val onNoPart = setOf(
    "cabin air filter", "seat belt", "steering wheel", "key battery", "key fob battery", "fob battery", "rear wiper", "rear windshield",
)

private class Phrase(val words: List<String>, val part: CarPart?) {
    fun startsAt(place: Int, said: List<String>): Boolean =
        place + words.size <= said.size && words.indices.all { said[place + it] == words[it] || said[place + it] == words[it] + "s" }
}

private val longestFirst: List<Phrase> =
    (CarPart.entries.flatMap { part -> part.phrases.map { Phrase(it.split(" "), part) } } + onNoPart.map { Phrase(it.split(" "), null) })
        .sortedByDescending { it.words.size }

private fun partsNamedIn(text: String): Set<CarPart> {
    val said = text.lowercase().map { if (it.isLetterOrDigit()) it else ' ' }.joinToString("").split(" ").filter(String::isNotEmpty)
    val parts = mutableSetOf<CarPart>()
    var place = 0
    while (place < said.size) {
        val phrase = longestFirst.firstOrNull { it.startsAt(place, said) }
        phrase?.part?.let(parts::add)
        place += phrase?.words?.size ?: 1
    }
    return parts
}
