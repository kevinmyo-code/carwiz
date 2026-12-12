package app.otto

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.otto.log.shareDebugLog
import app.otto.theme.OttoTheme
import app.otto.ui.CallViewModel
import app.otto.ui.GarageViewModel
import app.otto.ui.OttoApp
import app.otto.voice.voiceLog

class MainActivity : ComponentActivity() {
    private val garage: GarageViewModel by viewModels {
        viewModelFactory {
            initializer {
                val app = application as OttoApplication
                GarageViewModel(app.garage, app.carWatch)
            }
        }
    }

    private val calls: CallViewModel by viewModels {
        viewModelFactory {
            initializer {
                val app = application as OttoApplication
                CallViewModel(app.currentCall, voiceLog(app.debugLog))
            }
        }
    }

    override fun onStart() {
        super.onStart()
        (application as OttoApplication).background.gate.appShown(true)
    }

    override fun onStop() {
        if (!isChangingConfigurations) (application as OttoApplication).background.gate.appShown(false)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        calls.showLiveCall()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OttoTheme {
                val app = application as OttoApplication
                OttoApp(garage, calls, app.background.refusal.raised, onShareLog = { shareDebugLog(this, app.debugLog) })
            }
        }
    }
}
