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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.AccountStop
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
    onChat: (Boolean) -> Unit = {},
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
    val onCall = OttoTheme.colors.onCall
    Column(modifier.background(OttoTheme.colors.callPage)) {
        TopBar(onLeave, tint = onCall) {
            Column(Modifier.weight(1f).padding(end = OttoSpace.near)) {
                Text(stringResource(R.string.call_title), style = OttoTheme.type.subtitle, color = onCall)
                Text(
                    listOfNotNull(stringResource(R.string.call_role), carName).joinToString(PARTS_APART),
                    style = OttoTheme.type.small,
                    color = onCall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            callTime()?.let { Text(it, style = OttoTheme.type.subtitle, color = onCall) }
        }
        if (demoVoice) Chip(stringResource(R.string.call_demo_voice), ChipTone.Neutral, Modifier.padding(horizontal = OttoSpace.section))
        TranscriptRoom(
            stateBlock = { StateBlock(look, holdHint(state)) },
            transcript = { if (state.focus) FocusStage(state.deck) else CallTranscript(state.transcript, thumbnails, Modifier.padding(top = OttoSpace.row)) },
            notices = { Notices(mic, state.bluetoothInSettings, notificationsOff && !state.call.over, state.photoTrouble, state.stop, onOpenAppSettings) },
            modifier = Modifier.weight(1f),
        )
        if (state.typing) MessageField(onType, Modifier.padding(horizontal = OttoSpace.row, vertical = OttoSpace.near))
        CallKeys(
            state = state,
            onSwitch = onSwitch,
            onChat = onChat,
            onMute = onMute,
            onApp = onLeave,
            photoKey = photoButton,
            modifier = Modifier.padding(start = OttoSpace.gutter, end = OttoSpace.gutter, top = OttoSpace.gutter),
        )
        HangUpPill(
            stringResource(if (state.call.over) R.string.close else R.string.hang_up),
            onClick = onHangUp,
            modifier = Modifier.padding(start = OttoSpace.row, end = OttoSpace.row, top = OttoSize.hangUpAbove, bottom = OttoSize.hangUpBelow),
        )
    }
}

@Composable
private fun StateBlock(look: CallLook, @StringRes hint: Int?) {
    val onCall = OttoTheme.colors.onCall
    Column(Modifier.fillMaxWidth().padding(horizontal = OttoSpace.section).padding(top = OttoSpace.near)) {
        Text(
            stringResource(look.word),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = OttoTheme.type.hero,
            color = onCall,
        )
        CallMeter(look.motion, MeterSurface.Call, Modifier.padding(top = OttoSize.meterAbove))
        hint?.let { Text(stringResource(it), Modifier.padding(top = OttoSpace.near), style = OttoTheme.type.small, color = onCall) }
    }
}

@Composable
private fun Notices(mic: MicAccess, bluetoothInSettings: Boolean, notificationsOff: Boolean, photoTrouble: PhotoTrouble?, stop: AccountStop?, onOpenAppSettings: () -> Unit) {
    Column(Modifier.padding(horizontal = OttoSpace.row), verticalArrangement = Arrangement.spacedBy(OttoSpace.apart)) {
        stop?.let { Banner(stringResource(R.string.call_account_stopped), line = stringResource(stopText(it))) }
        MicNotice(mic, onOpenAppSettings)
        if (bluetoothInSettings) BluetoothNotice(onOpenAppSettings)
        if (notificationsOff) NotificationsOffNotice(onOpenAppSettings)
        photoTrouble?.let { Banner(stringResource(troubleText(it))) }
    }
}

@StringRes
private fun stopText(stop: AccountStop): Int = when (stop) {
    AccountStop.CartesiaCredits -> R.string.call_account_cartesia_credits
    AccountStop.BedrockCredits -> R.string.call_account_bedrock_credits
    AccountStop.BedrockQuota -> R.string.call_account_bedrock_quota
    AccountStop.BedrockAccess -> R.string.call_account_bedrock_access
    AccountStop.AppUnconfirmed -> R.string.call_account_app_unconfirmed
}

@StringRes
private fun troubleText(trouble: PhotoTrouble): Int = when (trouble) {
    PhotoTrouble.Unreadable -> R.string.call_photo_unreadable
    PhotoTrouble.CallOver -> R.string.call_photo_call_over
    PhotoTrouble.NoPhotoApp -> R.string.call_photo_no_app
    PhotoTrouble.CameraRefused -> R.string.call_photo_camera_refused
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
