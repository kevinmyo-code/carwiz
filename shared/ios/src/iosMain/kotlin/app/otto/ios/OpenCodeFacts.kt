package app.otto.ios

import app.otto.cartools.CodeFactsPage
import kotlinx.coroutines.CoroutineScope

class OpenCodeFacts internal constructor(page: CodeFactsPage, scope: CoroutineScope, onChange: (CodeFactsView) -> Unit) {
    private val watch = PageWatch(scope, page.shown) { onChange(codeFactsView(it)) }

    fun inFront(on: Boolean) = watch.inFront(on)

    fun close() = watch.close()
}
