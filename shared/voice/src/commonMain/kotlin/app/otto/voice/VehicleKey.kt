package app.otto.voice

import app.otto.model.CarDetails

data class VehicleKey(val make: String, val model: String, val year: Int) {
    val spoken: String get() = "$year $make $model"

    val several: String get() = "$year $model" + if (model.endsWith("s", ignoreCase = true)) "" else "s"

    companion object {
        fun of(details: CarDetails): VehicleKey? {
            val make = details.make ?: return null
            val model = details.model ?: return null
            val year = details.year ?: return null
            return VehicleKey(make, model, year)
        }

        internal fun notKnownYet(details: CarDetails): String {
            val missing = listOfNotNull("make".takeIf { details.make == null }, "model".takeIf { details.model == null }, "year".takeIf { details.year == null })
            val verb = if (missing.size == 1) "is" else "are"
            return "the car's ${spokenList(missing)} $verb not known yet"
        }

        private fun spokenList(words: List<String>): String = when (words.size) {
            1 -> words.single()
            2 -> words.joinToString(" and ")
            else -> words.dropLast(1).joinToString(", ") + ", and " + words.last()
        }
    }
}
