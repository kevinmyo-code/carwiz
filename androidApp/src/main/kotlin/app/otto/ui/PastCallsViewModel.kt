package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.voice.CallHistory
import app.otto.voice.CallMemory
import app.otto.voice.CallRating
import app.otto.voice.PastCall
import app.otto.voice.PastCallEdits
import app.otto.voice.PastCalls
import app.otto.voice.PastCallsToast
import app.otto.voice.RateAsk
import app.otto.voice.TranscriptUploader
import kotlinx.coroutines.flow.StateFlow

class PastCallsViewModel(history: CallHistory, uploader: TranscriptUploader, memory: CallMemory) : ViewModel() {
    private val edits = PastCallEdits(history, uploader, memory, viewModelScope)

    val calls: StateFlow<PastCalls> = edits.calls
    val toast: StateFlow<PastCallsToast?> = edits.toast
    val rateAsk: StateFlow<RateAsk?> = edits.rateAsk

    fun delete(call: PastCall) = edits.delete(call)

    fun deleteAll() = edits.deleteAll()

    fun rate(ask: RateAsk, rating: CallRating) = edits.rate(ask, rating)

    fun toastGone(toast: PastCallsToast) = edits.toastGone(toast)
}
