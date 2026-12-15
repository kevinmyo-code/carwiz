package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallCard
import app.otto.voice.CallState
import app.otto.voice.CardDeck
import app.otto.voice.MicAccess
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who
import kotlin.time.Duration.Companion.seconds

@Composable
fun CallScreen(
    state: CallScreenState,
    onType: (String) -> Unit,
    onSwitch: (AudioMode) -> Unit,
    onHangUp: () -> Unit,
    modifier: Modifier = Modifier,
    onMute: (Boolean) -> Unit = {},
    onLeave: () -> Unit = {},
    carName: String? = null,
    callTime: () -> String? = { null },
    mic: MicAccess = MicAccess.Allowed,
    notificationsOff: Boolean = false,
    onOpenAppSettings: () -> Unit = {},
    demoVoice: Boolean = false,
    photoButton: @Composable () -> Unit = {},
    thumbnails: Thumbnails = remember { Thumbnails() },
) {
    val look = callLook(state)
    Column(modifier.background(OttoTheme.colors.callPage)) {
        TopBar(onLeave) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.call_title), style = OttoTheme.type.title, color = OttoTheme.colors.ink)
                carName?.let { Text(it.uppercase(), style = OttoTheme.type.label, color = OttoTheme.colors.muted) }
            }
            CallTimeText(callTime)
        }
        if (demoVoice) Tag(stringResource(R.string.call_demo_voice), TagTone.Neutral, Modifier.padding(horizontal = OttoSpace.gutter))
        TranscriptRoom(
            stateBlock = { StateBlock(look, holdHint(state)) { if (state.focus) CallCaption(state.transcript.lastOrNull()) } },
            transcript = { if (state.focus) FocusStage(state.deck) else CallTranscript(state.transcript, thumbnails) },
            notices = { Notices(mic, state.bluetoothInSettings, notificationsOff && !state.call.over, state.photoTrouble, onOpenAppSettings) },
            modifier = Modifier.weight(1f),
        )
        if (state.typing) MessageField(onType, Modifier.padding(horizontal = OttoSpace.gutter, vertical = OttoSpace.near))
        CallKeys(
            state = state,
            onSwitch = onSwitch,
            onMute = onMute,
            onHangUp = onHangUp,
            onApp = onLeave,
            photoKey = photoButton,
            modifier = Modifier.padding(top = OttoSpace.gutter, bottom = OttoSpace.section),
        )
    }
}

@Composable
private fun StateBlock(look: CallLook, @StringRes hint: Int?, caption: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = OttoSpace.gutter, vertical = OttoSpace.section),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(OttoSpace.row),
    ) {
        Text(
            stringResource(look.word).uppercase(),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = OttoTheme.type.state,
            color = OttoTheme.colors.ink,
            textAlign = TextAlign.Center,
        )
        CallMeter(look.motion)
        hint?.let { Muted(stringResource(it)) }
        caption()
    }
}

@Composable
private fun Notices(mic: MicAccess, bluetoothInSettings: Boolean, notificationsOff: Boolean, photoTrouble: PhotoTrouble?, onOpenAppSettings: () -> Unit) {
    Column(Modifier.padding(horizontal = OttoSpace.gutter), verticalArrangement = Arrangement.spacedBy(OttoSpace.row)) {
        MicNotice(mic, onOpenAppSettings)
        if (bluetoothInSettings) BluetoothNotice(onOpenAppSettings)
        if (notificationsOff) NotificationsOffNotice(onOpenAppSettings)
        photoTrouble?.let { Muted(stringResource(troubleText(it))) }
    }
}

@Composable
private fun CallTimeText(time: () -> String?) {
    time()?.let { Text(it, style = OttoTheme.type.title, color = OttoTheme.colors.muted) }
}

@StringRes
private fun troubleText(trouble: PhotoTrouble): Int = when (trouble) {
    PhotoTrouble.Unreadable -> R.string.call_photo_unreadable
    PhotoTrouble.CallOver -> R.string.call_photo_call_over
    PhotoTrouble.NoPhotoApp -> R.string.call_photo_no_app
}

@PreviewLightDark
@Composable
private fun CallPreview() {
    OttoTheme {
        CallScreen(
            state = CallScreenState(
                CallState.Speaking,
                listOf(TranscriptLine(Who.Otto, "Otto here."), TranscriptLine(Who.User, "The engine light came on."), TranscriptLine(Who.Otto, "Let me read the codes.")),
                AudioMode.Speaker,
                length = { 84.seconds },
                deck = CardDeck.Empty.showing(CallCard.TroubleCode("P0420", "Catalyst efficiency below threshold, bank 1")),
            ),
            onType = {},
            onSwitch = {},
            onHangUp = {},
            carName = "Daily driver",
            callTime = { "1:24" },
            modifier = Modifier.fillMaxSize(),
            photoButton = { CallKey(stringResource(R.string.call_photo), OttoIcons.Camera, onClick = {}) },
        )
    }
}
