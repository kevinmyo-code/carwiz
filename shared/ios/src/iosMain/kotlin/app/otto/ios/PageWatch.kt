package app.otto.ios

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

internal class PageWatch<T>(private val scope: CoroutineScope, private val page: Flow<T>, private val onChange: (T) -> Unit) {
    private var watching: Job? = null

    init {
        inFront(true)
    }

    fun inFront(on: Boolean) {
        if (on == (watching != null)) return
        watching?.cancel()
        watching = if (on) scope.launch { page.collect { onChange(it) } } else null
    }

    fun close() = scope.cancel()
}
