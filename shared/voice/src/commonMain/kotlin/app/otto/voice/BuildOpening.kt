package app.otto.voice

import app.otto.model.BuildFacts
import app.otto.model.Engine

internal object BuildOpening {
    private const val RECALLS = "Want me to check its recalls?"
    private const val CODES = "Want to go over what I found?"

    fun build(facts: BuildFacts): String = "I looked up your ${facts.car ?: "car"}. ${built(facts)}"

    fun codes(car: CarSnapshot): String? {
        val scan = car as? CarSnapshot.Scanned ?: return null
        val found = scan.codes?.distinctBy(CarCode::code)?.size ?: return null
        if (found == 0 && (scan.bmwCodes as? BmwEngineCodes.Read)?.codes.orEmpty().isNotEmpty()) return null
        return when (found) {
            0 -> "Your last scan found no trouble codes."
            1 -> "Your last scan found 1 trouble code."
            else -> "Your last scan found $found trouble codes."
        }
    }

    fun offer(car: CarSnapshot): String = if ((car as? CarSnapshot.Scanned)?.codes.isNullOrEmpty()) RECALLS else CODES

    private fun built(facts: BuildFacts): String {
        val plant = facts.build.plant?.let { "It was built in ${it.place}" }
        val engine = engine(facts)
        val power = facts.build.horsepower?.let { "${engine?.let { said -> "its $said" } ?: "it"} made $it horsepower when it was new" }
        val rest = power ?: engine?.let { "it came with the $it" }
        return when {
            plant == null -> checkNotNull(rest) { "build facts to tell name the plant or the power" }.replaceFirstChar(Char::uppercase)
            rest == null -> plant
            else -> "$plant, and $rest"
        } + "."
    }

    private fun engine(facts: BuildFacts): String? {
        val burns = facts.engine as? Engine.Combustion ?: return null
        val named = facts.build.engineForm != null && burns.cylinders != null
        return listOfNotNull("${burns.liters} liter", facts.engineKind, "engine".takeUnless { named }).joinToString(" ")
    }
}
