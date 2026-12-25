package app.otto.voice

import app.otto.model.LeakingFluid

internal object FluidLeakReport {
    private const val NOT_SURE = "not_sure"
    val FLUIDS: List<String> = LeakingFluid.entries.map { it.words.argument } + NOT_SURE

    private val WARNING_WHEN_UNSURE =
        "If it smells of fuel: ${LeakingFluid.Fuel.words.warning} If it may be brake fluid: ${LeakingFluid.BrakeFluid.words.warning}"

    private val NOT_WATER =
        "If it has a color, a smell, or a slick feel, it is not water: call ${OttoTool.CheckFluidLeak.toolName} again with $NOT_SURE."

    private val WHICH_FLUID =
        "Once the user's answers point to one fluid, call ${OttoTool.CheckFluidLeak.toolName} again with it for its own warning."

    private const val GENERAL_ONLY =
        "You may name the usual places from general knowledge only if you say they are general and not checked for this car."

    private const val PARKED_AND_COOL =
        "How to check: look only while the car is parked with the engine off and cool. If the user is driving, offer to start once they have stopped. Never send them under a car that only a jack holds up."
    private const val ONE_SPOT_AT_A_TIME =
        "Give one spot at a time and wait for the user to look. Fluid runs down and back, so ask for the highest wet point, not the drip."
    private const val ASK_FOR_A_PHOTO = "Ask for a photo of the spot. Then say what the photo shows and how sure you are."
    private const val NEVER_BEFORE_LOOKING = "Never say a part is leaking until the user has looked and what they see matches its spot."
    private val OFFER_THE_GUIDE = "When a spot matches and names a guide, offer it, then call ${OttoTool.RepairGuide.toolName} with that id."
    private const val NONE_MATCHES = "If no spot matches, say so, and say a shop can find the leak with UV dye."

    fun of(car: CarSnapshot, book: FluidLeakBook, asked: String?): ToolAnswer {
        if (asked == NOT_SURE) return ToolAnswer.Told(report(car, book.forCar(car.details), fluid = null))
        val fluid = LeakingFluid.entries.firstOrNull { it.words.argument == asked }
            ?: return ToolAnswer.Told("No leak check: fluid must be one of ${FLUIDS.joinToString()}.")
        val spots = book.forCar(car.details).filter { it.fluid == fluid }
        return ToolAnswer.Told(report(car, spots, fluid), listOf(LookUpCards.fluidLeak(fluid, spots)))
    }

    private fun report(car: CarSnapshot, leaks: List<FluidLeakFacts>, fluid: LeakingFluid?): String = buildList {
        add("Say this first: ${fluid?.words?.warning ?: WARNING_WHEN_UNSURE}")
        if (fluid == null) addAll(tellingFluidsApart())
        if (fluid == LeakingFluid.Water && leaks.isEmpty()) {
            add(NOT_WATER)
            return@buildList
        }
        val spots = if (car is CarSnapshot.Guest) leaks.map { it.copy(guide = null) } else leaks
        addAll(if (spots.isEmpty()) noSpots(car, fluid) else listed(car, spots, fluid))
        addAll(howToCheck(offersGuide = spots.any { it.guide != null }))
    }.joinToString("\n")

    private fun tellingFluidsApart(): List<String> =
        listOf("How to tell the fluids apart:") + LeakingFluid.entries.map { "- ${it.words.spoken}: ${it.words.signs}." } + WHICH_FLUID

    private fun listed(car: CarSnapshot, spots: List<FluidLeakFacts>, fluid: LeakingFluid?): List<String> =
        listOf("The app's checked ${leakOf(fluid)} spots for the ${VehicleKey.of(car.details)?.spoken ?: "car"}, in the order to check them:") +
            spots.mapIndexed { index, spot -> "${index + 1}. ${spot.part}${spot.fluidNamed(fluid)}: ${spot.look}${spot.guide?.let { " Guide: $it." }.orEmpty()}" }

    private fun FluidLeakFacts.fluidNamed(asked: LeakingFluid?): String = if (asked == null) " (${fluid.words.spoken})" else ""

    private fun noSpots(car: CarSnapshot, fluid: LeakingFluid?): List<String> {
        val vehicle = VehicleKey.of(car.details)
        val missing = when {
            vehicle == null -> VehicleKey.notKnownYet(car.details)
            car.details.engine == null -> "the car's engine size is not known yet"
            else -> null
        }
        return listOfNotNull(
            "The app has no checked ${leakOf(fluid)} spots for ${vehicle?.let { "the ${it.spoken}" } ?: "this car"}. Say so.",
            missing?.let { "The checked spots depend on the car, and $it. ${askFor(car)}" },
            GENERAL_ONLY,
        )
    }

    private fun askFor(car: CarSnapshot): String {
        val keeps = if (car is CarSnapshot.Guest) OttoTool.UseAnotherCar else OttoTool.SaveCarDetails
        return "Unless the user has said they do not know, ask for it, send it with ${keeps.toolName}, then call ${OttoTool.CheckFluidLeak.toolName} again."
    }

    private fun leakOf(fluid: LeakingFluid?): String = fluid?.let { "${it.words.spoken} leak" } ?: "leak"

    private fun howToCheck(offersGuide: Boolean): List<String> = listOfNotNull(
        PARKED_AND_COOL,
        ONE_SPOT_AT_A_TIME,
        ASK_FOR_A_PHOTO,
        NEVER_BEFORE_LOOKING,
        OFFER_THE_GUIDE.takeIf { offersGuide },
        NONE_MATCHES,
    )
}
