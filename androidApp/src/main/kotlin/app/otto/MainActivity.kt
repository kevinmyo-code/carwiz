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
import app.otto.storage.FileText
import app.otto.theme.OttoTheme
import app.otto.ui.GarageViewModel
import app.otto.ui.OttoApp
import java.io.File

class MainActivity : ComponentActivity() {
    private val garage: GarageViewModel by viewModels {
        viewModelFactory {
            initializer {
                val store = GarageStore(
                    FileText(File(applicationContext.filesDir, "garage.json")),
                    FileText(File(applicationContext.filesDir, "garage-unreadable.json")),
                )
                GarageViewModel(SavedGarage(store), BleRadio(applicationContext))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OttoTheme {
                OttoApp(garage)
            }
        }
    }
}
