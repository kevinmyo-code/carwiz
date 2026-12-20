package app.otto.ios

import app.otto.garage.SavedCar
import app.otto.garage.guide.RepairGuide
import app.otto.garage.guide.checkedRepairGuides

class RepairGuideView internal constructor(
    val key: String,
    val title: String,
    val signs: String,
    val difficulty: String,
    val time: String,
    val tools: List<String>,
    val parts: List<String>,
    val steps: List<String>,
    val cautions: List<String>,
    val source: String,
)

internal fun repairGuides(car: SavedCar): List<RepairGuideView> = checkedRepairGuides.forCar(car.details).map(::guideView)

private fun guideView(guide: RepairGuide): RepairGuideView =
    RepairGuideView(guide.id, guide.title, guide.signs, guide.difficulty.name, guide.time, guide.tools, guide.parts, guide.steps, guide.cautions, guide.source)
