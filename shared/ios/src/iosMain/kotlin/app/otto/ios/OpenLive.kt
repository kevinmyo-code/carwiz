package app.otto.ios

import app.otto.garage.CarWatch
import app.otto.model.Units
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class OpenLive internal constructor(private val watch: CarWatch, units: Units, private val scope: CoroutineScope, onChange: (LiveBoardView) -> Unit) {
    init {
        watch.showLive(true)
        scope.launch { watch.liveBoard(units).collect { onChange(LiveBoardView(it)) } }
    }

    fun close() {
        watch.showLive(false)
        scope.cancel()
    }
}
