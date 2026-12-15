package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.voice.CallMemory
import app.otto.voice.MemoryItem
import app.otto.voice.MemoryShelf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MemoryViewModel(private val memory: CallMemory) : ViewModel() {
    private val notChanged = MutableStateFlow(false)

    val shelf: StateFlow<MemoryShelf> = memory.shelf.stateIn(viewModelScope, SharingStarted.Eagerly, MemoryShelf.Loading)
    val failed: StateFlow<Boolean> = notChanged.asStateFlow()

    fun forget(item: MemoryItem) = change { memory.forget(item) }

    fun forgetEverything() = change { memory.forgetEverything() }

    private fun change(work: suspend () -> Boolean) {
        viewModelScope.launch { notChanged.value = !work() }
    }
}
