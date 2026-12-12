package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.Units
import app.otto.model.known

internal data class HeardOdometer(val said: Int, val miles: Miles, val confirmed: Boolean)

internal data class HeardDetails(
    val details: CarDetails,
    val odometer: HeardOdometer?,
    val notKnown: Set<CriticalDetail>,
    val notUnderstood: List<String>,
)

internal object CarDetailsArguments {
    private const val MAKE = "make"
    private const val MODEL = "model"
    private const val YEAR = "year"
    private const val LITERS = "engine_liters"
    private const val CYLINDERS = "cylinders"
    private const val ELECTRIC = "electric_motor"
    private const val FUEL = "fuel"
    private const val ODOMETER_PREFIX = "odometer_"
    const val ODOMETER_CONFIRMED = "odometer_confirmed"
    private const val NOT_KNOWN = "not_known"
    val detailNames = mapOf(
        CriticalDetail.Make to "make",
        CriticalDetail.Model to "model",
        CriticalDetail.Year to "year",
        CriticalDetail.Engine to "engine",
        CriticalDetail.Fuel to "fuel",
        CriticalDetail.Odometer to "odometer",
    )
    private val YEARS = 1900..2100
    private const val LONGEST_NAME = 40

    private fun odometer(units: Units) = ODOMETER_PREFIX + units.distance.spoken

    fun parameters(units: Units) = listOf(
        ToolParameter(MAKE, ParameterType.Text, "Who built the car, such as Subaru.", required = false),
        ToolParameter(MODEL, ParameterType.Text, "The model, such as Outback.", required = false),
        ToolParameter(YEAR, ParameterType.Integer, "The model year.", required = false),
        ToolParameter(LITERS, ParameterType.Number, "The engine size in liters, such as 2.5.", required = false),
        ToolParameter(CYLINDERS, ParameterType.Integer, "How many cylinders the engine has. Send it with engine_liters.", required = false),
        ToolParameter(ELECTRIC, ParameterType.YesNo, "True when the car has an electric motor and no combustion engine.", required = false),
        ToolParameter(FUEL, ParameterType.OneOf(Fuel.entries.map { it.name }), "The fuel type.", required = false),
        ToolParameter(odometer(units), ParameterType.Integer, "What the odometer shows now, in ${units.distance.spoken}.", required = false),
        ToolParameter(
            ODOMETER_CONFIRMED,
            ParameterType.YesNo,
            "True only when this tool asked you to check an odometer reading and the user confirmed the number.",
            required = false,
        ),
        ToolParameter(
            NOT_KNOWN,
            ParameterType.Text,
            "The details the user said they do not know, separated by commas, from: ${detailNames.values.joinToString()}.",
            required = false,
        ),
    )

    fun heard(arguments: Map<String, String>, units: Units): HeardDetails {
        val given = arguments.mapValues { it.value.trim() }.filterValues { it.isNotEmpty() }
        val notUnderstood = mutableListOf<String>()
        fun <T> read(name: String, parse: (String) -> T?): T? =
            given[name]?.let { text -> parse(text) ?: null.also { notUnderstood += "$name \"$text\"" } }
        val year = read(YEAR) { wholeNumber(it)?.takeIf { year -> year in YEARS } }
        val liters = read(LITERS) { it.toDoubleOrNull()?.takeIf { liters -> liters > 0 } }
        val cylinders = read(CYLINDERS) { wholeNumber(it)?.takeIf { count -> count > 0 } }
        val electric = read(ELECTRIC) { it.toBooleanStrictOrNull() }
        val engine = when {
            electric == true -> Engine.ElectricMotor
            liters != null -> Engine.Combustion(liters, cylinders)
            else -> null.also { if (cylinders != null) notUnderstood += "$CYLINDERS without $LITERS" }
        }
        val details = CarDetails(
            make = given[MAKE]?.let(::cleanName),
            model = given[MODEL]?.let(::cleanName),
            year = year,
            engine = engine,
            fuel = read(FUEL) { name -> Fuel.entries.firstOrNull { it.name.equals(name, ignoreCase = true) } },
        )
        val confirmed = read(ODOMETER_CONFIRMED) { it.toBooleanStrictOrNull() } ?: false
        val odometer = read(odometer(units)) { text ->
            wholeNumber(text)?.takeIf { it >= 0 }?.let { HeardOdometer(it, units.distance.toMiles(it), confirmed) }
        }
        val notKnown = given[NOT_KNOWN]?.split(",").orEmpty().map(String::trim).filter(String::isNotEmpty).mapNotNull { name ->
            detailNamed(name).also { if (it == null) notUnderstood += "$NOT_KNOWN \"$name\"" }
        }
        val toldNow = details.known() + setOfNotNull(CriticalDetail.Odometer.takeIf { odometer != null })
        return HeardDetails(details, odometer, notKnown.toSet() - toldNow, notUnderstood)
    }

    private fun cleanName(text: String): String? =
        text.filterNot { it.isISOControl() || it.category == CharCategory.FORMAT }.trim().take(LONGEST_NAME).trimEnd().ifEmpty { null }

    private fun detailNamed(name: String): CriticalDetail? = detailNames.entries.firstOrNull { it.value.equals(name, ignoreCase = true) }?.key

    private fun wholeNumber(text: String): Int? = text.toDoubleOrNull()?.takeIf { it % 1.0 == 0.0 && it <= Int.MAX_VALUE }?.toInt()
}
