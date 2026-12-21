package app.otto.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import app.otto.ble.DongleCompanion
import app.otto.garage.NearbyAdapter

@Composable
internal fun rememberCompanionFirst(companion: DongleCompanion, onPick: (NearbyAdapter) -> Unit): (NearbyAdapter) -> Unit {
    var asking by rememberSaveable(stateSaver = AskingSaver) { mutableStateOf<NearbyAdapter?>(null) }
    val pick by rememberUpdatedState(onPick)
    val answered: () -> Unit = {
        val adapter = asking
        asking = null
        if (adapter != null) pick(adapter)
    }
    val dialog = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { answered() }
    return remember(companion, dialog) {
        { adapter ->
            if (asking == null) {
                asking = adapter
                companion.ask(adapter.address, onAsk = { dialog.launch(IntentSenderRequest.Builder(it).build()) }, onSkip = answered)
            }
        }
    }
}

private val AskingSaver = Saver<NearbyAdapter?, List<String?>>(
    save = { adapter -> adapter?.let { listOf(it.address, it.name) } },
    restore = { (address, name) -> NearbyAdapter(checkNotNull(address), name) },
)
