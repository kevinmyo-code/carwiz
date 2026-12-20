package app.otto.voice

internal object HeardTrim {
    fun spoken(message: ModelMessage): String = when (message) {
        is ModelMessage.OttoSaid -> message.text
        is ModelMessage.ToolAnswered -> message.told.orEmpty()
        else -> error("only spoken words and a line told beside a tool answer are trimmed to what was heard")
    }

    fun trimmed(message: ModelMessage, kept: String): ModelMessage? = when (message) {
        is ModelMessage.ToolAnswered -> message.copy(told = kept.ifBlank { null })
        else -> kept.takeIf { it.isNotBlank() }?.let(ModelMessage::OttoSaid)
    }
}
