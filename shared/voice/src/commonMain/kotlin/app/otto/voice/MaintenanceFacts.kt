package app.otto.voice

internal object MaintenanceFacts {
    private val LOGGING =
        "When the user tells you about a service, such as an oil change, save it with ${OttoTool.LogService.toolName}, with the " +
            "mileage if they know it. Read the entry back when the tool asks you to, and send it again confirmed only if the user " +
            "says it is right."

    val GUIDE = LOGGING
}
