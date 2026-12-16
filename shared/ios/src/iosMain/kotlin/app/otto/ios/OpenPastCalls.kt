package app.otto.ios

import app.otto.voice.PastCallEdits
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class OpenPastCalls internal constructor(private val edits: PastCallEdits, private val scope: CoroutineScope, onChange: (PastCallsPageView) -> Unit) {
    init {
        scope.launch {
            combine(edits.calls, edits.toast) { calls, toast -> PastCallsPageView(listView(calls), toast?.let(::PastCallsToastView)) }
                .collect { onChange(it) }
        }
    }

    fun delete(call: PastCallView) = edits.delete(call.call)

    fun deleteAll() = edits.deleteAll()

    fun toastGone(toast: PastCallsToastView) = edits.toastGone(toast.shown)

    fun close() = scope.cancel()
}
