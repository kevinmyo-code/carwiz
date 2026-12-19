package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent

@OptIn(ExperimentalCoroutinesApi::class)
internal abstract class WatchedDriveTest {
    protected val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    protected val vgate = NearbyAdapter("00:22", "Vgate iCar")
    protected val coolantAt95 = "0105" to "410587"
    protected val coolantAt116 = "0105" to "41059C"
    protected val coolantAt103 = "0105" to "41058F"
    protected val misfireStored = "03" to "43010301"
    protected val movingAt60 = "010D" to "410D3C"
    protected val parked = "010D" to "410D00"
    protected val carOff = arrayOf("0105" to "NO DATA", "010D" to "NO DATA")
    protected val bothBanksSupported = "0100" to "4100BFBFA813"
    protected val liveSilent = listOf("0105", "0106", "0107", "0108", "0109", "010D").map { it to "NO DATA" }.toTypedArray()
    protected val carCommands = healthyCar.keys.filter { it.first().isDigit() } + listOf("0105", "0106", "0107", "010D")
    protected val carAsleep = carCommands.map { it to "NO DATA" }.toTypedArray()
    protected val carAwake = healthyCar.filterKeys { it in carCommands }.toList().toTypedArray()
    protected val radio = FakeRadio().apply { replies = healthyCar + coolantAt95 }
    protected val foreground = MutableStateFlow(true)
    protected val alerts = mutableListOf<DriveAlert>()
    protected val garage = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))
    protected val driveFiles = MemoryDriveFiles()
    protected open val wallClock = at(1_000)

    protected fun TestScope.watch(): CarWatch {
        val watch = CarWatch(
            backgroundScope,
            radio,
            garage,
            SavedHold(MemoryFile()),
            foreground,
            appShown = MutableStateFlow(false),
            callUp = MutableStateFlow(false),
            now = { wallClock },
            time = testScheduler.timeSource,
            newId = { CarId("new") },
            decoder = vinNeverDecodes,
            drives = DriveBook(driveFiles),
        )
        backgroundScope.launch { watch.alerts.collect { alerts += it } }
        return watch
    }

    protected suspend fun TestScope.connectedWatch(): CarWatch {
        val watch = watch()
        watch.scanning.read(obdLink, target = null)
        runCurrent()
        assertEquals(LinkState.Connected(obdLink), watch.state.value)
        return watch
    }

    protected fun carSays(vararg replies: Pair<String, String>) {
        radio.replies = radio.replies + replies
        radio.links.forEach { it.replies = radio.replies }
    }

    protected fun sent(command: String) = radio.links.sumOf { link -> link.sent.count { it == command } }

    protected fun storedCode(text: String) = DriveAlert.NewCodes(listOf(NewCode(DtcCode.parse(text)!!, CodeKind.Stored)))

    protected val overheating = DriveAlert.Overheating(116.0)
}
