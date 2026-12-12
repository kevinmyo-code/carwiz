package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.voice.CallHistory
import app.otto.voice.PastCalls
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class PastCallsViewModel(private val history: CallHistory) : ViewModel() {
    val calls: StateFlow<PastCalls> = history.calls

    init {
        viewModelScope.launch { history.load() }
    }
}
