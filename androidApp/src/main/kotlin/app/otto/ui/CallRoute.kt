package app.otto.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.otto.voice.AudioMode
import app.otto.voice.MIC_PERMISSION
import app.otto.voice.micAllowed

@Composable
fun CallRoute(viewModel: CallViewModel, state: CallScreenState, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var waitingFor by rememberSaveable { mutableStateOf<AudioMode?>(null) }
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        waitingFor?.takeIf { granted }?.let(viewModel::switchTo)
        waitingFor = null
    }
    BackHandler(onBack = viewModel::hangUp)
    CallScreen(
        state = state,
        onType = viewModel::type,
        onSwitch = { mode ->
            if (!mode.spoken || context.micAllowed()) {
                viewModel.switchTo(mode)
            } else {
                waitingFor = mode
                askMic.launch(MIC_PERMISSION)
            }
        },
        onHangUp = viewModel::hangUp,
        modifier = modifier,
    )
}
