package app.otto.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.otto.voice.AudioMode
import app.otto.voice.CallAsk
import app.otto.voice.CallCar
import app.otto.voice.MIC_PERMISSION
import app.otto.voice.callPermissions
import app.otto.voice.micAllowed

@Composable
fun rememberCallStart(calls: CallViewModel): (CallCar, CallAsk?) -> Unit {
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { answers ->
        if (answers.isNotEmpty()) calls.startAskedCall(if (context.micAllowed()) AudioMode.Speaker else AudioMode.ChatOnly)
    }
    return remember(calls, ask) {
        { car, callAsk ->
            val missing = context.missing(callPermissions(context.micAllowed()))
            calls.askedToCall(car, callAsk, onlyForMic = MIC_PERMISSION in missing)
            if (missing.isEmpty()) calls.start(AudioMode.Speaker, car, callAsk) else ask.launch(missing.toTypedArray())
        }
    }
}
