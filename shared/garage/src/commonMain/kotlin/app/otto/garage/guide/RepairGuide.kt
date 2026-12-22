package app.otto.garage.guide

import app.otto.garage.playbook.CarMatch
import app.otto.model.CarDetails

data class RepairGuide(
    val id: String,
    val title: String,
    val cars: List<CarMatch>,
    val signs: String,
    val difficulty: Difficulty,
    val time: String,
    val tools: List<String>,
    val parts: List<String>,
    val steps: List<String>,
    val cautions: List<String>,
    val source: String,
    val runsTheEngine: Boolean = true,
) {
    init {
        require(KEBAB_CASE.matches(id)) { "a repair guide id is lowercase kebab-case, not \"$id\"" }
        require(cars.isNotEmpty()) { "repair guide $id names at least one car" }
        require(title.isNotBlank()) { "repair guide $id has a title" }
        require(signs.isNotBlank()) { "repair guide $id says the signs that point to the job" }
        require(time.isNotBlank()) { "repair guide $id says how long the job takes" }
        require(steps.isNotEmpty()) { "repair guide $id has at least one step" }
        require(source.startsWith("https://")) { "repair guide $id links its source over https, not \"$source\"" }
    }

    fun fits(car: CarDetails): Boolean = cars.any { it.fits(car) }

    private companion object {
        val KEBAB_CASE = Regex("[a-z0-9]+(-[a-z0-9]+)*")
    }
}
