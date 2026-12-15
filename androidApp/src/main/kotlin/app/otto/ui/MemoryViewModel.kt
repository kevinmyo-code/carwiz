package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.voice.CallMemory
import app.otto.voice.Forgetting
import app.otto.voice.Forgotten
import app.otto.voice.MemoryItem
import app.otto.voice.MemoryShelf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ForgetUndo(val id: Long, val forgotten: Forgotten)

class MemoryViewModel(private val memory: CallMemory) : ViewModel() {
    private val notChanged = MutableStateFlow(false)
    private val undoable = MutableStateFlow<ForgetUndo?>(null)
    private var undosShown = 0L

    val shelf: StateFlow<MemoryShelf> = memory.shelf.stateIn(viewModelScope, SharingStarted.Eagerly, MemoryShelf.Loading)
    val failed: StateFlow<Boolean> = notChanged.asStateFlow()
    val undo: StateFlow<ForgetUndo?> = undoable.asStateFlow()

    fun forget(item: MemoryItem) {
        viewModelScope.launch {
            val result = memory.forget(item)
            notChanged.value = result == Forgetting.Failed
            if (result is Forgetting.Forgot) undoable.value = ForgetUndo(++undosShown, result.undo)
        }
    }

    fun undo(shown: ForgetUndo) {
        if (!undoable.compareAndSet(shown, null)) return
        viewModelScope.launch { notChanged.value = !memory.restore(shown.forgotten) }
    }

    fun undoGone(shown: ForgetUndo) {
        undoable.compareAndSet(shown, null)
    }

    fun forgetEverything() {
        undoable.value = null
        viewModelScope.launch { notChanged.value = !memory.forgetEverything() }
    }
}
