package app.otto.voice

internal class PhotoOdometer(val rest: ModelEvent.ToolCall, private val reading: String) {
    val told: String
        get() = "The odometer was not saved: you read $reading from the photo, and the user has not said it. Ask first, such as " +
            "\"I see $reading on the dash, want me to save that?\" Save it only after they say yes, with " +
            "${CarDetailsArguments.ODOMETER_CONFIRMED} true."

    companion object {
        fun held(call: ModelEvent.ToolCall): PhotoOdometer? {
            if (call.name != OttoTool.SaveCarDetails.toolName) return null
            val (odometer, rest) = call.arguments.entries.partition { CarDetailsArguments.isOdometer(it.key) }
            val read = odometer.firstOrNull { it.key != CarDetailsArguments.ODOMETER_CONFIRMED } ?: return null
            val unit = CarDetailsArguments.odometerUnit(read.key)
            val value = read.value.toIntOrNull()
            val reading = if (unit != null && value != null) SaidDistance(value, unit).spoken else read.value
            return PhotoOdometer(call.copy(arguments = rest.associate { it.toPair() }), reading)
        }
    }
}
