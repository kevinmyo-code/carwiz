package app.otto.voice

internal const val OTHER_VALUE = "other"

internal fun yesNoLogged(value: String): String? = value.takeIf { it == "true" || it == "false" }

internal object ToolArguments {
    private const val GIVEN = "given"
    private val shownByTool: Map<String, Map<String, (String) -> String?>> = mapOf(
        OttoTool.LogService.toolName to ServiceArguments.logged,
        OttoTool.SaveCarDetails.toolName to CarDetailsArguments.logged,
        OttoTool.SummarizeLiveData.toolName to mapOf(OttoTool.SECONDS_ARGUMENT to ::wholeSeconds),
    )

    fun logged(tool: String, arguments: Map<String, String>): String {
        val shown = shownByTool[tool].orEmpty()
        return arguments.entries.sortedBy { it.key }.joinToString(",") { (name, value) ->
            "$name:" + (shown[name]?.let { it(value.trim()) ?: OTHER_VALUE } ?: GIVEN)
        }
    }

    private fun wholeSeconds(value: String): String? = value.toDoubleOrNull()?.takeIf { it % 1.0 == 0.0 }?.toInt()?.toString()
}
