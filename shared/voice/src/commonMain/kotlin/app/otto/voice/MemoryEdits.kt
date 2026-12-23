package app.otto.voice

import app.otto.model.CarId
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MemoryEdits(private val memory: CallMemory, private val scope: CoroutineScope) {
    private val notChanged = MutableStateFlow(false)
    private val undoable = MutableStateFlow<ForgetUndo?>(null)
    private var undosShown = 0L

    val shelf: StateFlow<MemoryShelf> = memory.shelf.stateIn(scope, SharingStarted.Eagerly, MemoryShelf.Loading)
    val failed: StateFlow<Boolean> = notChanged.asStateFlow()
    val undo: StateFlow<ForgetUndo?> = undoable.asStateFlow()

    fun learn(text: String, car: CarId?, then: (HandMemory) -> Unit) {
        scope.launch { then(memory.learn(text, car)) }
    }

    fun answer(answer: ProfileAnswer, then: (HandMemory) -> Unit) {
        scope.launch { then(memory.answer(answer)) }
    }

    fun forget(item: MemoryItem) {
        scope.launch {
            val result = memory.forget(item)
            notChanged.value = result == Forgetting.Failed
            if (result is Forgetting.Forgot) undoable.value = ForgetUndo(++undosShown, result.undo)
        }
    }

    fun undo(shown: ForgetUndo) {
        if (!undoable.compareAndSet(shown, null)) return
        scope.launch { notChanged.value = !memory.restore(shown.forgotten) }
    }

    fun undoGone(shown: ForgetUndo) {
        undoable.compareAndSet(shown, null)
    }

    fun forgetEverything() {
        undoable.value = null
        scope.launch { notChanged.value = !memory.forgetEverything() }
    }

    companion object {
        val UNDO_SHOWN_FOR = 6.seconds
    }
}
