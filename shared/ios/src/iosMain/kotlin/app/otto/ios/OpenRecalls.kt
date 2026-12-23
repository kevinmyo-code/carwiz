package app.otto.ios

import app.otto.cartools.RecallsPage
import kotlinx.coroutines.CoroutineScope

class OpenRecalls internal constructor(private val page: RecallsPage, scope: CoroutineScope, onChange: (RecallsView) -> Unit) {
    private val watch = PageWatch(scope, page.shown) { onChange(recallsView(it)) }

    fun tryAgain() = page.tryAgain()

    fun close() = watch.close()
}
