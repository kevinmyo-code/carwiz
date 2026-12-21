package app.otto.ios

import app.otto.voice.CallRating
import app.otto.voice.PastCallEdits
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class OpenPastCalls internal constructor(private val edits: PastCallEdits, private val scope: CoroutineScope, onChange: (PastCallsPageView) -> Unit) {
    init {
        scope.launch {
            combine(edits.calls, edits.toast, edits.rateAsk) { calls, toast, ask -> PastCallsPageView(listView(calls), toast?.let(::PastCallsToastView), ask?.let(::RateAskView)) }
                .collect { onChange(it) }
        }
    }

    fun delete(call: PastCallView) = edits.delete(call.call)

    fun deleteAll() = edits.deleteAll()

    fun rate(ask: RateAskView, rating: CallRating) = edits.rate(ask.ask, rating)

    fun toastGone(toast: PastCallsToastView) = edits.toastGone(toast.shown)

    fun close() = scope.cancel()
}
