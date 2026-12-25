package app.otto.ios

import app.otto.garage.CarWatch
import app.otto.obd.DebugLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class BackgroundLink(private val radio: CoreBluetoothRadio, private val watch: CarWatch, log: DebugLog) {
    private val backgroundTime = BackgroundTime(watch.state, log)

    fun start(main: CoroutineScope) {
        radio.openIfAllowed()
        main.launch { backgroundTime.run(radio.linkChanges) }
        main.launch { watch.adaptersToReach.collect(radio::standFor) }
        main.launch { radio.arrivals.collect(watch::adapterNearby) }
    }
}
