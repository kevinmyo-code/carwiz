package app.otto.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.OttoApplication
import app.otto.voice.AudioMode
import app.otto.voice.MIC_PERMISSION
import app.otto.voice.micAccess
import app.otto.voice.micAllowed

@Composable
fun CallRoute(viewModel: CallViewModel, state: CallScreenState, modifier: Modifier = Modifier, carName: String? = null, leaving: Boolean = false, reachesTheBars: Boolean = true) {
    val activity = checkNotNull(LocalActivity.current) { "the call screen needs an activity" }
    var mic by remember { mutableStateOf(activity.micAccess()) }
    var waitingFor by rememberSaveable { mutableStateOf<AudioMode?>(null) }
    val chatOpen by viewModel.chatOpen.collectAsStateWithLifecycle()
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        waitingFor?.takeIf { granted }?.let(viewModel::switchTo)
        waitingFor = null
        mic = activity.micAccess()
    }
    LifecycleResumeEffect(activity) {
        mic = activity.micAccess()
        onPauseOrDispose {}
    }
    val leave = { if (state.call.over) viewModel.hangUp() else viewModel.hide() }
    BackHandler(enabled = !leaving, onBack = leave)
    KeepScreenOn()
    if (reachesTheBars) LightBarIcons(activity.window)
    CallScreen(
        state = state.copy(chatOpen = chatOpen),
        onType = viewModel::type,
        onSwitch = { mode ->
            if (!mode.spoken || activity.micAllowed()) {
                viewModel.switchTo(mode)
            } else {
                waitingFor = mode
                askMic.launch(MIC_PERMISSION)
            }
        },
        onHangUp = viewModel::hangUp,
        modifier = modifier,
        onMute = viewModel::mute,
        onChat = viewModel::showChat,
        onLeave = leave,
        carName = carName,
        callTime = rememberCallTime(state.length),
        mic = mic,
        notificationsOff = rememberNotificationsOff() && !viewModel.notificationsNotAsked,
        onOpenAppSettings = activity::openAppSettings,
        demoVoice = (activity.application as OttoApplication).vendorWiring.demoVoice,
        photoButton = { CallPhotoButton(viewModel::photoChosen, viewModel::photoFailed) },
    )
}
