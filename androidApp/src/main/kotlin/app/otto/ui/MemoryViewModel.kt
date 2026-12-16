package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.voice.CallMemory
import app.otto.voice.MemoryEdits

class MemoryViewModel(memory: CallMemory) : ViewModel() {
    val edits = MemoryEdits(memory, viewModelScope)
}
