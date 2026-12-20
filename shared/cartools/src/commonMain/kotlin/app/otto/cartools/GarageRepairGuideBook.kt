package app.otto.cartools

import app.otto.garage.guide.Difficulty
import app.otto.garage.guide.RepairGuide
import app.otto.garage.guide.RepairGuides
import app.otto.model.CarDetails
import app.otto.voice.GuideDifficulty
import app.otto.voice.GuideFacts
import app.otto.voice.RepairGuideBook

class GarageRepairGuideBook(private val guides: RepairGuides) : RepairGuideBook {
    override fun forCar(car: CarDetails): List<GuideFacts> = guides.forCar(car).map(::facts)

    private fun facts(guide: RepairGuide): GuideFacts = GuideFacts(
        id = guide.id,
        title = guide.title,
        signs = guide.signs,
        difficulty = difficulty(guide.difficulty),
        time = guide.time,
        tools = guide.tools,
        parts = guide.parts,
        steps = guide.steps,
        cautions = guide.cautions,
        source = guide.source,
    )

    private fun difficulty(difficulty: Difficulty): GuideDifficulty = when (difficulty) {
        Difficulty.Easy -> GuideDifficulty.Easy
        Difficulty.Moderate -> GuideDifficulty.Moderate
        Difficulty.Hard -> GuideDifficulty.Hard
    }
}
