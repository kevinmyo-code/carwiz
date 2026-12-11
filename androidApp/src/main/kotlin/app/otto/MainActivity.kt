package app.otto

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.otto.ble.BleRadio
import app.otto.garage.GarageStore
import app.otto.garage.SavedGarage
import app.otto.log.shareDebugLog
import app.otto.photo.CameraShot
import app.otto.storage.FileText
import app.otto.storage.SetAsideFolder
import app.otto.theme.OttoTheme
import app.otto.ui.CallViewModel
import app.otto.ui.GarageViewModel
import app.otto.ui.OttoApp
import app.otto.voice.phoneCall
import app.otto.voice.voiceLog
import java.io.File
import kotlin.time.Clock

class MainActivity : ComponentActivity() {
    private val garage: GarageViewModel by viewModels {
        viewModelFactory {
            initializer {
                val log = (application as OttoApplication).debugLog
                val store = GarageStore(
                    FileText(File(applicationContext.filesDir, "garage.json")),
                    SetAsideFolder(applicationContext.filesDir, "garage-unreadable", Clock.System::now),
                    log,
                )
                GarageViewModel(SavedGarage(store), BleRadio(applicationContext, log), log)
            }
        }
    }

    private val calls: CallViewModel by viewModels {
        viewModelFactory {
            initializer {
                val log = (application as OttoApplication).debugLog
                val leftoverShot = CameraShot(applicationContext)
                CallViewModel(
                    newCall = { mode ->
                        leftoverShot.delete()
                        phoneCall(applicationContext, garage.car, log, mode)
                    },
                    log = voiceLog(log),
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OttoTheme {
                OttoApp(garage, calls, onShareLog = { shareDebugLog(this, (application as OttoApplication).debugLog) })
            }
        }
    }
}
