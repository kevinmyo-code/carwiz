package app.otto.voice

internal enum class CarAction(val wire: String) {
    Switch("switch"),
    Add("add"),
    Rename("rename"),
    Delete("delete"),
    SetVin("set_vin"),
    NameFound("name_found"),
    NotMine("not_mine"),
}

internal data class HeardCarAction(val action: CarAction, val car: String?, val name: String?, val vin: String?)

internal object ManageCarArguments {
    private const val ACTION = "action"
    private const val CAR = "car"
    private const val NAME = "name"
    private const val VIN = "vin"
    private const val LONGEST_NAME = 40
    private val actions = CarAction.entries.map { it.wire }

    val parameters = listOf(
        ToolParameter(
            ACTION,
            ParameterType.OneOf(actions),
            "${CarAction.Switch.wire} moves this call to another garage car. ${CarAction.Add.wire} makes a new car and moves the call to it. " +
                "${CarAction.NameFound.wire} saves the unknown car the adapter just read as the user's own, and ${CarAction.NotMine.wire} keeps it out of the garage.",
        ),
        ToolParameter(
            CAR,
            ParameterType.Text,
            "The garage car to change, by its name. Leave it out for the car this call is about. For name_found, the garage car it " +
                "already is; leave it out for a new one.",
            required = false,
        ),
        ToolParameter(NAME, ParameterType.Text, "The new name, for add, rename, or name_found. Only a name the user gave; without one the app names the car.", required = false),
        ToolParameter(VIN, ParameterType.Text, "For set_vin, on a car in the garage only: the 17 characters the user read out. For a car that is not theirs, use ${OttoTool.UseAnotherCar.toolName}.", required = false),
    )

    val logged: Map<String, (String) -> String?> = mapOf(ACTION to { said -> said.takeIf(actions::contains) })

    fun heard(arguments: Map<String, String>): HeardCarAction? {
        val action = CarAction.entries.firstOrNull { it.wire == arguments[ACTION]?.trim()?.lowercase() } ?: return null
        return HeardCarAction(action, arguments.given(CAR), arguments.given(NAME)?.take(LONGEST_NAME)?.trim(), arguments.given(VIN)?.filter(Char::isLetterOrDigit))
    }

    fun unknownAction(): String = "Nothing was changed. Not understood: action must be one of ${actions.joinToString(", ")}."

    private fun Map<String, String>.given(argument: String): String? = get(argument)?.trim()?.ifEmpty { null }
}
