package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Miles

private data class HeardDetails(val details: CarDetails, val odometer: Miles?, val notUnderstood: List<String>)

internal object CarDetailsTool {
    private const val MAKE = "make"
    private const val MODEL = "model"
    private const val YEAR = "year"
    private const val LITERS = "engine_liters"
    private const val CYLINDERS = "cylinders"
    private const val ELECTRIC = "electric_motor"
    private const val FUEL = "fuel"
    private const val ODOMETER = "odometer_miles"
    private val YEARS = 1900..2100

    val parameters = listOf(
        ToolParameter(MAKE, ParameterType.Text, "Who built the car, such as Subaru.", required = false),
        ToolParameter(MODEL, ParameterType.Text, "The model, such as Outback.", required = false),
        ToolParameter(YEAR, ParameterType.Integer, "The model year.", required = false),
        ToolParameter(LITERS, ParameterType.Number, "The engine size in liters, such as 2.5.", required = false),
        ToolParameter(CYLINDERS, ParameterType.Integer, "How many cylinders the engine has. Send it with engine_liters.", required = false),
        ToolParameter(ELECTRIC, ParameterType.YesNo, "True when the car has an electric motor and no combustion engine.", required = false),
        ToolParameter(FUEL, ParameterType.OneOf(Fuel.entries.map { it.name }), "The fuel type.", required = false),
        ToolParameter(ODOMETER, ParameterType.Integer, "What the odometer shows now, in miles.", required = false),
    )

    suspend fun save(arguments: Map<String, String>, book: CarDetailsBook): String {
        val heard = heard(arguments)
        val saved = savedWords(heard)
        val outcome = if (saved.isEmpty()) {
            "Nothing was saved."
        } else {
            when (book.save(heard.details, heard.odometer)) {
                SavedOn.SelectedCar -> saved.joinToString(", ", "Saved ", ".")
                SavedOn.NewCar -> saved.joinToString(", ", "Added the user's first car to the garage and saved ", ".")
            }
        }
        val notUnderstood = heard.notUnderstood.takeIf { it.isNotEmpty() }?.joinToString(", ", " Not understood, so not saved: ", ".")
        return outcome + notUnderstood.orEmpty()
    }

    private fun heard(arguments: Map<String, String>): HeardDetails {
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
            make = given[MAKE],
            model = given[MODEL],
            year = year,
            engine = engine,
            fuel = read(FUEL) { name -> Fuel.entries.firstOrNull { it.name.equals(name, ignoreCase = true) } },
        )
        val odometer = read(ODOMETER) { wholeNumber(it)?.takeIf { miles -> miles >= 0 }?.let(::Miles) }
        return HeardDetails(details, odometer, notUnderstood)
    }

    private fun savedWords(heard: HeardDetails): List<String> = with(heard.details) {
        listOfNotNull(
            make?.let { "make $it" },
            model?.let { "model $it" },
            year?.let { "year $it" },
            engine?.let(::engineWords),
            fuel?.let { "fuel ${it.name}" },
            heard.odometer?.let { "odometer ${it.value} miles" },
        )
    }

    private fun engineWords(engine: Engine): String = when (engine) {
        Engine.ElectricMotor -> "an electric motor"
        is Engine.Combustion -> "engine ${engine.liters} L" + (engine.cylinders?.let { " with $it cylinders" } ?: "")
    }

    private fun wholeNumber(text: String): Int? = text.toDoubleOrNull()?.takeIf { it % 1.0 == 0.0 && it <= Int.MAX_VALUE }?.toInt()
}
