package app.otto.voice

internal object FreezeFrameReport {
    fun answer(frame: StoredFrame): ToolAnswer = ToolAnswer.Told(of(frame), listOfNotNull((frame as? StoredFrame.Frame)?.let(CallCard::FreezeFrame)))

    fun of(frame: StoredFrame): String = when (frame) {
        is StoredFrame.Unavailable -> "The freeze frame was not read: ${frame.reason}."
        StoredFrame.NoneStored -> "When the call started, the car had no freeze frame stored. A car saves one only when a trouble code sets, and clearing the codes erases it."
        is StoredFrame.Frame -> stored(frame)
    }

    private fun stored(frame: StoredFrame.Frame): String = buildList {
        add("Freeze frame saved when ${frame.code} set${frame.meaning?.let { " ($it)" } ?: ""}:")
        frame.values.forEach { add("- ${it.name}: ${it.said()}") }
        if (frame.notInFrame.isNotEmpty()) add("Not in this freeze frame: ${frame.notInFrame.joinToString()}.")
        add("These values are a snapshot from the moment the code set, read when the call started, not live values.")
    }.joinToString("\n")

    private fun FrameValue.said(): String = when (measured) {
        is Measured.Value -> amount(measured.value)
        is Measured.Failed -> "not read (${measured.reason})"
    }
}
