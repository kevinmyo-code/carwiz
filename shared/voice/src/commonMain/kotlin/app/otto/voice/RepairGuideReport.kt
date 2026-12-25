package app.otto.voice

internal object RepairGuideReport {
    const val GENERAL_ONLY =
        "You may give general steps from your own knowledge only if the user wants them: say they are general and not checked " +
            "for this car, and point the user to a shop manual for the car or a mechanic."

    private val HOW_TO_GUIDE =
        "How to guide it: first say the cautions, then the tools and parts the user needs, and ask whether they are ready. Then " +
            "give one step at a time, in plain words, and wait for the user to say they are done before you give the next step. " +
            "Do the job only while the car is parked: if the user is driving, offer to start once they have stopped. If what the " +
            "user sees does not match a step, stop and say to check a shop manual for the car or ask a mechanic. Never read the source link aloud."

    fun of(car: CarSnapshot, book: RepairGuideBook, asked: String?): ToolAnswer {
        val vehicle = VehicleKey.of(car.details)
            ?: return ToolAnswer.Told(
                "No guides looked up: ${VehicleKey.notKnownYet(car.details)}. Ask for it and save it with " +
                    "${OttoTool.SaveCarDetails.toolName}, then call ${OttoTool.RepairGuide.toolName} again. $GENERAL_ONLY",
            )
        val guides = book.forCar(car.details)
        val id = asked?.trim()?.takeIf { it.isNotEmpty() } ?: return ToolAnswer.Told(listed(vehicle, guides), LookUpCards.guideForStoredCode(car, guides))
        val guide = guides.firstOrNull { it.id == id }
            ?: return ToolAnswer.Told("No guide with the id \"$id\" fits the ${vehicle.spoken}.\n" + listed(vehicle, guides))
        return ToolAnswer.Told(full(vehicle, guide), listOf(LookUpCards.guide(guide)))
    }

    private fun listed(vehicle: VehicleKey, guides: List<GuideFacts>): String {
        if (guides.isEmpty()) return "The app has no checked repair guide for the ${vehicle.spoken}. Say so. $GENERAL_ONLY"
        return buildList {
            add(
                "The app's checked repair guides for the ${vehicle.spoken}. Match the user's problem to a guide by its signs, then " +
                    "call ${OttoTool.RepairGuide.toolName} again with that guide's id for the full guide. If no guide fits the " +
                    "problem, say the app has no checked guide for it. $GENERAL_ONLY",
            )
            guides.forEach { add("- ${it.id}: ${it.title}. Signs: ${sentence(it.signs)} Difficulty: ${it.difficulty.spoken}. Time: ${it.time}.") }
        }.joinToString("\n")
    }

    private fun full(vehicle: VehicleKey, guide: GuideFacts): String = buildList {
        add("The app's checked repair guide for the ${vehicle.spoken}: ${guide.title}.")
        add("Signs: ${sentence(guide.signs)}")
        add("Difficulty: ${guide.difficulty.spoken}. Time: ${guide.time}.")
        add("Tools: ${guide.tools.joinToString().ifEmpty { "none named" }}.")
        add("Parts: ${guide.parts.joinToString().ifEmpty { "none" }}.")
        if (guide.cautions.isNotEmpty()) {
            add("Cautions:")
            guide.cautions.forEach { add("- $it") }
        }
        add("Steps:")
        guide.steps.forEachIndexed { index, step -> add("${index + 1}. $step") }
        add("Source: ${guide.source}")
        add(HOW_TO_GUIDE)
    }.joinToString("\n")

    private fun sentence(text: String): String = text.trim().removeSuffix(".") + "."
}
