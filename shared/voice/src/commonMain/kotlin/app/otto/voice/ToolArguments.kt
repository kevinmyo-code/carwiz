package app.otto.voice

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal const val OTHER_VALUE = "other"

internal fun yesNoLogged(value: String): String? = value.takeIf { it == "true" || it == "false" }

internal object ToolArguments {
    private const val GIVEN = "given"
    private val shownByTool: Map<String, Map<String, (String) -> String?>> = mapOf(
        OttoTool.LogService.toolName to ServiceArguments.logged,
        OttoTool.SetServiceInterval.toolName to ServiceArguments.logged,
        OttoTool.SaveCarDetails.toolName to CarDetailsArguments.logged,
        OttoTool.SummarizeLiveData.toolName to mapOf(OttoTool.SECONDS_ARGUMENT to ::wholeSeconds),
        OttoTool.LinkFix.toolName to LinkFixTool.logged,
        OttoTool.ManageCar.toolName to ManageCarArguments.logged,
    )

    private val neverKept: Map<String, Set<String>> = mapOf(OttoTool.UseAnotherCar.toolName to setOf(GuestCarArguments.VIN))

    fun logged(tool: String, arguments: Map<String, String>): String {
        val shown = shownByTool[tool].orEmpty()
        return arguments.entries.sortedBy { it.key }.joinToString(",") { (name, value) ->
            "$name:" + (shown[name]?.let { it(value.trim()) ?: OTHER_VALUE } ?: GIVEN)
        }
    }

    fun full(tool: String, arguments: Map<String, String>): String =
        JsonObject(arguments.mapValues { (name, value) -> JsonPrimitive(if (name in neverKept[tool].orEmpty()) GIVEN else value) }).toString()

    private fun wholeSeconds(value: String): String? = value.toDoubleOrNull()?.takeIf { it % 1.0 == 0.0 }?.toInt()?.toString()
}

enum class ToolArgsShown {
    Logged,
    Full,
    ;

    fun shown(tool: String, arguments: Map<String, String>): String = when (this) {
        Logged -> ToolArguments.logged(tool, arguments)
        Full -> ToolArguments.full(tool, arguments)
    }
}
