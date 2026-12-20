package app.otto.cartools

import app.otto.garage.guide.Difficulty
import app.otto.garage.guide.RepairGuide
import app.otto.garage.guide.RepairGuides
import app.otto.garage.playbook.CarMatch
import app.otto.model.CarDetails
import app.otto.voice.GuideDifficulty
import app.otto.voice.GuideFacts
import kotlin.test.Test
import kotlin.test.assertEquals

class GarageRepairGuideBookTest {
    private fun cherokeeGuide(id: String, difficulty: Difficulty) = RepairGuide(
        id = id,
        title = "Water pump",
        cars = listOf(CarMatch("Jeep", setOf("Cherokee"), 1991..2001)),
        signs = "Coolant drips from the weep hole.",
        difficulty = difficulty,
        time = "2 to 3 hours",
        tools = listOf("Fan clutch wrench"),
        parts = listOf("Water pump", "Gasket"),
        steps = listOf("Drain the coolant.", "Take the fan off."),
        cautions = listOf("Work on a cold engine."),
        source = "https://example.com/water-pump",
    )

    private val cherokee = CarDetails("Jeep", "Cherokee", 1998, null, null)

    @Test
    fun eachGuideThatFitsTheCarReachesOttoWithEveryFact() {
        val book = GarageRepairGuideBook(RepairGuides(listOf(cherokeeGuide("cherokee-water-pump", Difficulty.Moderate))))
        assertEquals(
            listOf(
                GuideFacts(
                    id = "cherokee-water-pump",
                    title = "Water pump",
                    signs = "Coolant drips from the weep hole.",
                    difficulty = GuideDifficulty.Moderate,
                    time = "2 to 3 hours",
                    tools = listOf("Fan clutch wrench"),
                    parts = listOf("Water pump", "Gasket"),
                    steps = listOf("Drain the coolant.", "Take the fan off."),
                    cautions = listOf("Work on a cold engine."),
                    source = "https://example.com/water-pump",
                ),
            ),
            book.forCar(cherokee),
        )
    }

    @Test
    fun eachDifficultyKeepsItsMeaning() {
        val guides = Difficulty.entries.map { cherokeeGuide("job-${it.name.lowercase()}", it) }
        assertEquals(
            listOf(GuideDifficulty.Easy, GuideDifficulty.Moderate, GuideDifficulty.Hard),
            GarageRepairGuideBook(RepairGuides(guides)).forCar(cherokee).map { it.difficulty },
        )
    }

    @Test
    fun aCarNoGuideFitsGetsNone() {
        val book = GarageRepairGuideBook(RepairGuides(listOf(cherokeeGuide("cherokee-water-pump", Difficulty.Moderate))))
        assertEquals(emptyList(), book.forCar(CarDetails("Honda", "Accord", 2016, null, null)))
    }
}
