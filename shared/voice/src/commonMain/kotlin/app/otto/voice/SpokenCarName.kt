package app.otto.voice

internal sealed interface CarMatch {
    data class One(val car: OwnCar) : CarMatch

    data object NoCar : CarMatch

    data object Several : CarMatch
}

internal object SpokenCarName {
    private val fillers = setOf("my", "our", "the", "a")

    fun find(said: String, cars: List<OwnCar>): CarMatch {
        val words = words(said).ifEmpty { return CarMatch.NoCar }
        val fits = cars.filter { same(it.name, said) }.ifEmpty { cars.filter { known(it).containsAll(words) } }
        return when (fits.size) {
            0 -> CarMatch.NoCar
            1 -> CarMatch.One(fits.single())
            else -> CarMatch.Several
        }
    }

    fun same(one: String, other: String): Boolean = joined(one) == joined(other)

    private fun known(car: OwnCar): Set<String> = with(car.details) {
        listOfNotNull(car.name, year?.toString(), make, model).flatMapTo(mutableSetOf()) { words(it) + joined(it) }
    }

    private fun joined(text: String): String = words(text).joinToString("")

    private fun words(text: String): List<String> = spokenWords(text).filterNot(fillers::contains)
}
