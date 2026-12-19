package app.otto.voice

import kotlinx.coroutines.flow.Flow

interface LiveConnection {
    val events: Flow<LiveEvent>

    fun userStarted()

    fun heard(window: AudioWindow)

    fun userFinished()

    fun note(text: String)

    fun ask(text: String, photo: Photo? = null)

    fun answer(call: LiveEvent.ToolCall, reply: ToolReply)

    fun close()
}
