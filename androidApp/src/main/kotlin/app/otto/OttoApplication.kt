package app.otto

import android.app.Application
import app.otto.ble.BleRadio
import app.otto.car.carSnapshot
import app.otto.car.newCarId
import app.otto.garage.CarWatch
import app.otto.garage.GarageStore
import app.otto.garage.SavedGarage
import app.otto.log.AndroidDebugLog
import app.otto.log.RollingLogFile
import app.otto.photo.cameraShot
import app.otto.storage.FileText
import app.otto.storage.SetAsideFolder
import app.otto.voice.CarSnapshot
import app.otto.voice.ClipPicker
import app.otto.voice.CurrentCall
import app.otto.voice.VendorWiring
import app.otto.voice.phoneCall
import app.otto.voice.voiceLog
import java.io.File
import kotlin.random.Random
import kotlin.time.Clock
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class OttoApplication : Application() {
    private val scope = MainScope()

    val debugLog: AndroidDebugLog by lazy { AndroidDebugLog(RollingLogFile(File(filesDir, "logs"))) }

    val clips: ClipPicker by lazy { ClipPicker(VendorWiring.clips, Random.Default) }

    val garage: SavedGarage by lazy {
        SavedGarage(
            GarageStore(
                FileText(File(filesDir, "garage.json")),
                SetAsideFolder(filesDir, "garage-unreadable", Clock.System::now),
                debugLog,
            ),
        )
    }

    val carWatch: CarWatch by lazy {
        CarWatch(scope, BleRadio(this, debugLog), garage, Clock.System::now, ::newCarId, debugLog)
    }

    private val car: StateFlow<CarSnapshot> by lazy {
        garage.garage.map(::carSnapshot).stateIn(scope, SharingStarted.Eagerly, CarSnapshot.NoCar)
    }

    val currentCall: CurrentCall by lazy {
        CurrentCall(scope, { mode -> phoneCall(this, car, clips, debugLog, mode) }, voiceLog(debugLog), cameraShot(this)::delete)
    }
}
