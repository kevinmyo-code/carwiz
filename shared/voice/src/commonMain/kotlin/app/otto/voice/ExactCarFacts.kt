package app.otto.voice

import app.otto.model.BodyStyle
import app.otto.model.Build
import app.otto.model.Cab
import app.otto.model.Candidate
import app.otto.model.CarDetails
import app.otto.model.DecodeWarning
import app.otto.model.Drive
import app.otto.model.Engine
import app.otto.model.ExactCar
import app.otto.model.Gearbox
import app.otto.model.Induction
import app.otto.model.Transmission

internal object ExactCarFacts {
    val inductionWords = mapOf(
        Induction.Turbocharged to "turbocharged",
        Induction.Supercharged to "supercharged",
        Induction.Twincharged to "turbocharged and supercharged",
    )

    private val warningWords = mapOf(
        DecodeWarning.CheckDigitWrong to "the VIN's check digit does not match the rest of it",
        DecodeWarning.ModelYearWrong to "the model year in the VIN may be wrong",
    )

    private val bodyWords = mapOf(
        BodyStyle.Sedan to "sedan",
        BodyStyle.Coupe to "coupe",
        BodyStyle.Convertible to "convertible",
        BodyStyle.Roadster to "roadster",
        BodyStyle.Hatchback to "hatchback",
        BodyStyle.Wagon to "wagon",
        BodyStyle.Suv to "SUV",
        BodyStyle.Crossover to "crossover",
        BodyStyle.Minivan to "minivan",
        BodyStyle.Van to "van",
        BodyStyle.Pickup to "pickup",
    )

    private val driveWords = mapOf(
        Drive.FrontWheel to "front-wheel drive",
        Drive.RearWheel to "rear-wheel drive",
        Drive.AllWheel to "all-wheel drive",
        Drive.FourWheel to "four-wheel drive",
    )

    private val gearboxWords = mapOf(
        Gearbox.Automatic to "automatic",
        Gearbox.Manual to "manual",
        Gearbox.Cvt to "CVT",
        Gearbox.DualClutch to "dual-clutch",
        Gearbox.AutomatedManual to "automated manual",
    )

    private val cabWords = mapOf(
        Cab.Regular to "regular cab",
        Cab.Extended to "extended cab",
        Cab.Crew to "crew cab",
        Cab.Mega to "mega cab",
    )

    fun engine(engine: Engine): String = when (engine) {
        Engine.ElectricMotor -> "electric motor"
        is Engine.Combustion -> listOfNotNull(
            "${engine.liters} L engine" + (engine.cylinders?.let { " with $it cylinders" } ?: ""),
            engine.name?.let { "called $it" },
            engine.code?.let { "engine code $it" },
            engine.induction?.let(inductionWords::getValue),
        ).joinToString(", ")
    }

    fun buildLine(build: Build): String? = buildWords(build).takeIf { it.isNotEmpty() }?.let { "- Build: ${it.joinToString(", ")}." }

    fun decodeLine(warnings: Set<DecodeWarning>): String? {
        if (warnings.isEmpty()) return null
        val reasons = warnings.sorted().joinToString(" and ", transform = warningWords::getValue)
        return "- The VIN decode may be wrong: $reasons. Do not treat the details it gave, the engine above all, as certain."
    }

    fun exactLine(exact: ExactCar, details: CarDetails): String? = when (exact) {
        ExactCar.Resolved -> "- The exact engine is known, so a weak point you mention can be one reported for this engine."
        ExactCar.Doubtful ->
            "- The engine code comes from that doubtful VIN decode, so the exact engine is not certain. " +
                "If you mention a weak point, say you are not sure it applies to this car's engine."
        ExactCar.Unknown -> UNSURE.takeIf { details.model != null }
        is ExactCar.Ambiguous ->
            "- The exact variant is not settled. It is one of these: ${exact.candidates.joinToString("; ", transform = ::candidate)}. " +
                "Before you speak of weak points or anything else that depends on the variant, ask the user one question " +
                "that names these options, and never guess which one it is."
    }

    private const val UNSURE =
        "- The exact engine variant is not known. If you mention a weak point, say you are not sure it applies to this car's engine."

    private fun candidate(candidate: Candidate): String = (listOf(engine(candidate.engine)) + buildWords(candidate.build)).joinToString(", ")

    private fun buildWords(build: Build): List<String> = listOfNotNull(
        build.trim?.let { "$it trim" },
        build.series?.let { "series $it" },
        build.body?.let(bodyWords::getValue),
        build.transmission?.let(::transmission),
        build.drive?.let(driveWords::getValue),
        build.cab?.let(cabWords::getValue),
        build.horsepower?.let { "$it horsepower when new" },
        build.plant?.let { "built in ${it.place}" },
    )

    private fun transmission(transmission: Transmission): String =
        listOfNotNull(transmission.speeds?.let { "$it-speed" }, gearboxWords.getValue(transmission.gearbox)).joinToString(" ") + " transmission"
}
