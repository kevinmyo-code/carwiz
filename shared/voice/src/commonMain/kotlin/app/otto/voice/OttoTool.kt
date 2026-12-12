package app.otto.voice

import app.otto.model.Units
import kotlin.time.Instant

sealed interface ParameterType {
    data object Integer : ParameterType
    data object Number : ParameterType
    data object Text : ParameterType
    data object YesNo : ParameterType
    data class OneOf(val values: List<String>) : ParameterType
}

data class ToolParameter(val name: String, val type: ParameterType, val description: String, val required: Boolean = true)

enum class OttoTool(val toolName: String, val description: String, val parameters: (Units) -> List<ToolParameter>) {
    ReadLiveData(
        "read_live_data",
        "Read the newest live value of everything the car reports during this call, such as engine speed, " +
            "vehicle speed, coolant temperature, load, fuel trims, and oxygen sensors, each with its age.",
        { emptyList() },
    ),
    SummarizeLiveData(
        "summarize_live_data",
        "Summarize the car's live values over the last few seconds of this call: the lowest, the highest, and " +
            "the newest value of each, with when each happened. Use it after a road test or when the user " +
            "describes something the car just did.",
        { listOf(ToolParameter("seconds", ParameterType.Integer, "How many seconds back to look, from 10 to 300.")) },
    ),
    SaveCarDetails(
        "save_car_details",
        "Save details about the user's car that the user just told you, such as its make, model, year, engine, " +
            "fuel type, or what the odometer shows. Send only the details the user gave.",
        CarDetailsArguments::parameters,
    ),
    ;

    companion object {
        private val SECONDS = 10..300

        suspend fun answer(call: ModelEvent.ToolCall, live: LiveWindow, book: CarDetailsBook, units: Units, now: Instant): String =
            when (entries.firstOrNull { it.toolName == call.name } ?: error("Otto has no tool named ${call.name}")) {
                ReadLiveData -> LiveReport.now(live)
                SummarizeLiveData -> call.arguments["seconds"]?.toDoubleOrNull()?.toInt()
                    ?.let { LiveReport.summary(live, it.coerceIn(SECONDS)) }
                    ?: "No summary: seconds must be a whole number from ${SECONDS.first} to ${SECONDS.last}."
                SaveCarDetails -> CarDetailsTool.save(call.arguments, book, units, now)
            }
    }
}
