package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
import app.otto.model.Units
import app.otto.model.known
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

internal data class HeardOdometer(val said: SaidDistance, val confirmed: Boolean)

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
    private const val INDUCTION = "engine_induction"
    private const val ENGINE_NAME = "engine_name"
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
    val logged: Map<String, (String) -> String?> = mapOf(
        NOT_KNOWN to { value -> namesIn(value).joinToString("+") { detailNamed(it)?.let(detailNames::getValue) ?: OTHER_VALUE } },
        ODOMETER_CONFIRMED to ::yesNoLogged,
        ELECTRIC to ::yesNoLogged,
        FUEL to { value -> fuelNamed(value)?.name },
        INDUCTION to { value -> inductionNamed(value)?.name },
    )
    private val VEHICLE = setOf(MAKE, MODEL, YEAR)
    private const val FIRST_VIN_YEAR = 1981
    private val LITERS_RANGE = 0.5..10.0
    private val CYLINDER_COUNTS = 1..16
    private const val LONGEST_NAME = 40

    private fun odometer(units: Units) = ODOMETER_PREFIX + units.distance.spoken

    fun parameters(units: Units) = listOf(
        ToolParameter(MAKE, ParameterType.Text, "Who built the car, such as Subaru.", required = false),
        ToolParameter(MODEL, ParameterType.Text, "The model, such as Outback.", required = false),
        ToolParameter(YEAR, ParameterType.Integer, "The model year.", required = false),
        ToolParameter(LITERS, ParameterType.Number, "The engine size in liters, such as 2.5, never cubic centimetres.", required = false),
        ToolParameter(CYLINDERS, ParameterType.Integer, "How many cylinders the engine has. Send it with engine_liters.", required = false),
        ToolParameter(
            INDUCTION,
            ParameterType.OneOf(Induction.entries.map { it.name }),
            "Turbocharged for any turbo, twin turbo included. Twincharged only for a turbo and a supercharger together. " +
                "Leave it out when the user did not say. Send it with engine_liters.",
            required = false,
        ),
        ToolParameter(
            ENGINE_NAME,
            ParameterType.Text,
            "The engine's family name, such as EcoBoost, Hemi or Coyote, never its size. Send it with engine_liters.",
            required = false,
        ),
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

    fun vehicleParameters(units: Units): List<ToolParameter> = parameters(units).filter { it.name in VEHICLE }

    fun vehicle(arguments: Map<String, String>, now: Instant, zone: TimeZone): HeardDetails =
        heard(arguments.filterKeys { it in VEHICLE }, Units.UsCustomary, now, zone)

    fun heard(arguments: Map<String, String>, units: Units, now: Instant, zone: TimeZone): HeardDetails {
        val given = arguments.mapValues { it.value.trim() }.filterValues { it.isNotEmpty() }
        val notUnderstood = mutableListOf<String>()
        fun <T> read(name: String, hint: String? = null, parse: (String) -> T?): T? = given[name]?.let { text ->
            parse(text) ?: null.also { notUnderstood += "$name \"$text\"" + hint?.let { " ($it)" }.orEmpty() }
        }
        val years = FIRST_VIN_YEAR..CalendarDay.onPhone(now, zone).year + 1
        val year = read(YEAR, "send a model year from ${years.first} to ${years.last}") { wholeNumber(it)?.takeIf { year -> year in years } }
        val liters = read(LITERS, "send liters from ${LITERS_RANGE.start} to ${LITERS_RANGE.endInclusive}, such as 2.0 for a 1998 cc engine") {
            it.toDoubleOrNull()?.takeIf { liters -> liters in LITERS_RANGE }
        }
        val cylinders = read(CYLINDERS, "send ${CYLINDER_COUNTS.first} to ${CYLINDER_COUNTS.last}") {
            wholeNumber(it)?.takeIf { count -> count in CYLINDER_COUNTS }
        }
        val induction = read(INDUCTION, parse = ::inductionNamed)
        val family = given[ENGINE_NAME]?.let(::cleanName)
        val electric = read(ELECTRIC) { it.toBooleanStrictOrNull() }
        val engine = when {
            electric == true -> Engine.ElectricMotor
            liters != null -> Engine.Combustion(liters, cylinders, induction = induction, family = family)
            else -> null.also {
                notUnderstood += listOfNotNull(
                    CYLINDERS.takeIf { cylinders != null },
                    INDUCTION.takeIf { induction != null },
                    ENGINE_NAME.takeIf { family != null },
                ).map { "$it without $LITERS" }
            }
        }
        val details = CarDetails(
            make = given[MAKE]?.let(::cleanName),
            model = given[MODEL]?.let(::cleanName),
            year = year,
            engine = engine,
            fuel = read(FUEL, parse = ::fuelNamed),
        )
        val confirmed = read(ODOMETER_CONFIRMED) { it.toBooleanStrictOrNull() } ?: false
        val odometer = read(odometer(units)) { text ->
            wholeNumber(text)?.takeIf { it >= 0 }?.let { HeardOdometer(SaidDistance(it, units.distance), confirmed) }
        }
        val notKnown = given[NOT_KNOWN]?.let(::namesIn).orEmpty().mapNotNull { name ->
            detailNamed(name).also { if (it == null) notUnderstood += "$NOT_KNOWN \"$name\"" }
        }
        val toldNow = details.known() + setOfNotNull(CriticalDetail.Odometer.takeIf { odometer != null })
        return HeardDetails(details, odometer, notKnown.toSet() - toldNow, notUnderstood)
    }

    private fun cleanName(text: String): String? =
        text.filterNot { it.isISOControl() || it.category == CharCategory.FORMAT }.trim().take(LONGEST_NAME).trimEnd().ifEmpty { null }

    private fun namesIn(list: String): List<String> = list.split(",").map(String::trim).filter(String::isNotEmpty)

    private fun fuelNamed(name: String): Fuel? = Fuel.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }

    private fun inductionNamed(name: String): Induction? = Induction.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }

    private fun detailNamed(name: String): CriticalDetail? = detailNames.entries.firstOrNull { it.value.equals(name, ignoreCase = true) }?.key

    private fun wholeNumber(text: String): Int? = text.toDoubleOrNull()?.takeIf { it % 1.0 == 0.0 && it <= Int.MAX_VALUE }?.toInt()
}
