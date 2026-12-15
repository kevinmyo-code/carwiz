package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.voice.CallHistory
import app.otto.voice.CallMemory
import app.otto.voice.CallSave
import app.otto.voice.DeleteOutcome
import app.otto.voice.PastCall
import app.otto.voice.PastCalls
import app.otto.voice.TranscriptUploader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PastCallsViewModel(private val history: CallHistory, private val uploader: TranscriptUploader, private val memory: CallMemory) : ViewModel() {
    private val shown = MutableStateFlow<PastCallsToast?>(null)
    private var toastsShown = 0L

    val calls: StateFlow<PastCalls> = history.calls
    val toast: StateFlow<PastCallsToast?> = shown.asStateFlow()

    init {
        viewModelScope.launch { history.load() }
        viewModelScope.launch { history.saves.collect { show(it.notice()) } }
    }

    fun delete(call: PastCall) {
        viewModelScope.launch {
            val forgot = memory.deleted(call.started)
            when {
                uploader.deleteCall(call.started) == DeleteOutcome.NotDeleted -> show(PastCallsNotice.CallNotDeleted)
                !forgot -> show(PastCallsNotice.CallNotesNotCleared)
            }
        }
    }

    fun deleteAll() {
        viewModelScope.launch {
            val forgot = memory.deletedAll()
            when {
                uploader.deleteAllCalls() == DeleteOutcome.NotDeleted -> show(PastCallsNotice.CallsNotDeleted)
                !forgot -> show(PastCallsNotice.CallsNotesNotCleared)
            }
        }
    }

    fun toastGone(toast: PastCallsToast) {
        shown.compareAndSet(toast, null)
    }

    private fun show(notice: PastCallsNotice) {
        toastsShown++
        shown.value = PastCallsToast(toastsShown, notice)
    }
}

private fun CallSave.notice(): PastCallsNotice = when (this) {
    CallSave.Saved -> PastCallsNotice.Saved
    CallSave.NotSaved -> PastCallsNotice.NotSaved
}
