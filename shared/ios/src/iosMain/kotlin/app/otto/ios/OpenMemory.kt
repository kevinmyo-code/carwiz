package app.otto.ios

import app.otto.model.CarId
import app.otto.voice.CallMemory
import app.otto.voice.MemoryEdits
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class OpenMemory internal constructor(memory: CallMemory, remembers: StateFlow<Boolean>, carNames: Flow<Map<CarId, String>>, private val scope: CoroutineScope, onChange: (MemoryPageView) -> Unit) {
    private val edits = MemoryEdits(memory, scope)

    init {
        scope.launch {
            combine(edits.shelf, remembers, edits.failed, edits.undo, carNames) { shelf, on, failed, undo, names ->
                MemoryPageView(shelfView(shelf, names), on, failed, undo?.let(::UndoView))
            }.collect { onChange(it) }
        }
    }

    fun forget(row: MemoryRowView) = edits.forget(row.item)

    fun undo(shown: UndoView) = edits.undo(shown.shown)

    fun undoGone(shown: UndoView) = edits.undoGone(shown.shown)

    fun forgetEverything() = edits.forgetEverything()

    fun close() = scope.cancel()
}
