package app.otto.voice

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PastCallEdits(private val history: CallHistory, private val deletes: CallDeletes, private val memory: CallMemory, private val scope: CoroutineScope) {
    private val shown = MutableStateFlow<PastCallsToast?>(null)
    private var toastsShown = 0L

    val calls: StateFlow<PastCalls> = history.calls
    val toast: StateFlow<PastCallsToast?> = shown.asStateFlow()
    val rateAsk: StateFlow<RateAsk?> = history.rateAsk.stateIn(scope, SharingStarted.WhileSubscribed(), null)

    init {
        scope.launch { history.load() }
        scope.launch { history.saves.collect { show(it.notice()) } }
    }

    fun delete(call: PastCall) {
        scope.launch {
            val forgot = memory.deleted(call.started)
            when {
                deletes.deleteCall(call.started) == DeleteOutcome.NotDeleted -> show(PastCallsNotice.CallNotDeleted)
                !forgot -> show(PastCallsNotice.CallNotesNotCleared)
            }
        }
    }

    fun deleteAll() {
        scope.launch {
            val forgot = memory.deletedAll()
            when {
                deletes.deleteAllCalls() == DeleteOutcome.NotDeleted -> show(PastCallsNotice.CallsNotDeleted)
                !forgot -> show(PastCallsNotice.CallsNotesNotCleared)
            }
        }
    }

    fun rate(ask: RateAsk, rating: CallRating) {
        scope.launch {
            if (!history.rate(ask.started, rating)) show(PastCallsNotice.RatingNotSaved)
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
