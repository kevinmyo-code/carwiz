package app.otto.voice

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onEach

internal fun Flow<ModelEvent>.refusingToolCallsUnless(allowed: Boolean): Flow<ModelEvent> =
    if (allowed) this else onEach { if (it is ModelEvent.ToolCall) throw ToolCallNotAllowed(it.name) }

private class ToolCallNotAllowed(tool: String) : Exception("the model called $tool after it was told to answer without tools")
