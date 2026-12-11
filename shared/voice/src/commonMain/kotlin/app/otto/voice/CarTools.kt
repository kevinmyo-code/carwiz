package app.otto.voice

import kotlinx.coroutines.flow.StateFlow

interface CarTools {
    val car: StateFlow<CarSnapshot>

    suspend fun run(call: ModelEvent.ToolCall): String
}
