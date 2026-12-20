package app.otto.garage.guide

import app.otto.garage.playbook.CarMatch

internal val BMW_REPAIR_GUIDES: List<RepairGuide> = listOf(
    RepairGuide(
        id = "placeholder-bmw",
        title = "Placeholder BMW guide",
        cars = listOf(CarMatch("BMW", setOf("Placeholder"), IntRange.EMPTY)),
        signs = "Placeholder until the researched BMW guides land.",
        difficulty = Difficulty.Easy,
        time = "Placeholder",
        tools = emptyList(),
        parts = emptyList(),
        steps = listOf("Placeholder step."),
        cautions = emptyList(),
        source = "https://example.com/placeholder",
    ),
)
