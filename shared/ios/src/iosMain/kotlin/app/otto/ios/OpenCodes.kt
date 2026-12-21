package app.otto.ios

import app.otto.garage.CodesPage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class OpenCodes internal constructor(private val page: CodesPage, make: String?, private val scope: CoroutineScope, onChange: (CodesStepView) -> Unit) {
    init {
        scope.launch { page.step.collect { onChange(codesStepView(it, make)) } }
    }

    fun scan() = page.scan()

    fun askToClear() = page.askToClear()

    fun confirm() = page.confirm()

    fun cancel() = page.cancel()

    fun close() = scope.cancel()
}
