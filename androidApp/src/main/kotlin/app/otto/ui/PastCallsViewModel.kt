package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.voice.CallHistory
import app.otto.voice.CallSave
import app.otto.voice.PastCall
import app.otto.voice.PastCalls
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PastCallsViewModel(private val history: CallHistory) : ViewModel() {
    private val lastSave = MutableStateFlow<CallSave?>(null)

    val calls: StateFlow<PastCalls> = history.calls
    val saved: StateFlow<CallSave?> = lastSave.asStateFlow()

    init {
        viewModelScope.launch { history.load() }
        viewModelScope.launch { history.saves.collect { lastSave.value = it } }
    }

    fun delete(call: PastCall) {
        viewModelScope.launch { history.delete(call.started) }
    }

    fun deleteAll() {
        viewModelScope.launch { history.deleteAll() }
    }

    fun savedShown() {
        lastSave.value = null
    }
}
