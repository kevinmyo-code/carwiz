package app.otto.voice

import kotlinx.coroutines.flow.StateFlow

class SnapshotCarTools(override val car: StateFlow<CarSnapshot>) : CarTools {
    override suspend fun run(call: ModelEvent.ToolCall): String = error("Otto has no tool named ${call.name}")
}
