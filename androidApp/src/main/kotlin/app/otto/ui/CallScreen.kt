package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.CallState
import app.otto.voice.MicAccess
import app.otto.voice.TranscriptLine
import app.otto.voice.TranscriptLine.Who

@Composable
fun CallScreen(
    state: CallScreenState,
    onType: (String) -> Unit,
    onSwitch: (AudioMode) -> Unit,
    onHangUp: () -> Unit,
    modifier: Modifier = Modifier,
    mic: MicAccess = MicAccess.Allowed,
    notificationsOff: Boolean = false,
    onOpenAppSettings: () -> Unit = {},
    demoVoice: Boolean = false,
    photoButton: @Composable () -> Unit = {},
    thumbnails: Thumbnails = remember { Thumbnails() },
) {
    Column(modifier = modifier.padding(horizontal = 16.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.call_title), style = OttoTheme.type.title, color = OttoTheme.colors.ink)
            Muted(stringResource(statusText(state.call, state.mode)))
            if (demoVoice) Tag(stringResource(R.string.call_demo_voice), OttoTheme.colors.warning, OttoTheme.colors.onWarning)
        }
        ModeSwitch(state.mode, onSwitch, enabled = !state.call.over)
        MicNotice(mic, onOpenAppSettings)
        if (notificationsOff && !state.call.over) NotificationsOffNotice(onOpenAppSettings)
        TranscriptList(state.transcript, thumbnails, Modifier.weight(1f))
        state.photoTrouble?.let { Muted(stringResource(troubleText(it))) }
        if (state.mode == AudioMode.ChatOnly) MessageField(onType)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!state.call.over) photoButton()
            MainButton(
                stringResource(if (state.call.over) R.string.close else R.string.hang_up),
                onHangUp,
                Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ModeSwitch(mode: AudioMode, onSwitch: (AudioMode) -> Unit, enabled: Boolean) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        AudioMode.entries.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == mode,
                onClick = { onSwitch(option) },
                enabled = enabled,
                shape = SegmentedButtonDefaults.itemShape(index, AudioMode.entries.size),
            ) {
                Text(stringResource(modeName(option)), style = OttoTheme.type.label)
            }
        }
    }
}

@Composable
private fun TranscriptList(lines: List<TranscriptLine>, thumbnails: Thumbnails, modifier: Modifier = Modifier) {
    val list = rememberLazyListState()
    LaunchedEffect(lines.size, lines.lastOrNull()?.text?.length) {
        if (lines.isNotEmpty()) list.animateScrollToItem(lines.lastIndex)
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        state = list,
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(lines) { Line(it, thumbnails) }
    }
}

@Composable
private fun Line(line: TranscriptLine, thumbnails: Thumbnails) {
    val fromUser = line.who == Who.User
    val photo = line.photo
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start) {
        if (photo != null) PhotoBubble(photo, thumbnails) else TextBubble(line.text, fromUser)
    }
}

@Composable
private fun TextBubble(text: String, fromUser: Boolean) {
    Text(
        text,
        modifier = Modifier
            .widthIn(max = 300.dp)
            .background(if (fromUser) OttoTheme.colors.ink else OttoTheme.colors.card, OttoTheme.shapes.card)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        style = OttoTheme.type.body,
        color = if (fromUser) OttoTheme.colors.onInk else OttoTheme.colors.ink,
    )
}

@Composable
private fun MessageField(onType: (String) -> Unit) {
    var message by rememberSaveable { mutableStateOf("") }
    val send = {
        onType(message.trim())
        message = ""
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = message,
            onValueChange = { message = it },
            modifier = Modifier.weight(1f),
            label = { Text(stringResource(R.string.call_message)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { if (message.isNotBlank()) send() }),
        )
        QuietButton(stringResource(R.string.send), send, enabled = message.isNotBlank())
    }
}

@StringRes
private fun statusText(call: CallState, mode: AudioMode): Int = when (call) {
    CallState.PickingUp -> R.string.call_picking_up
    CallState.Listening -> if (mode.spoken) R.string.call_listening else R.string.call_chat_listening
    CallState.Thinking -> R.string.call_thinking
    CallState.Speaking -> R.string.call_speaking
    CallState.Ended -> R.string.call_ended
    CallState.Dropped -> R.string.call_dropped
}

@StringRes
private fun troubleText(trouble: PhotoTrouble): Int = when (trouble) {
    PhotoTrouble.Unreadable -> R.string.call_photo_unreadable
    PhotoTrouble.CallOver -> R.string.call_photo_call_over
    PhotoTrouble.NoPhotoApp -> R.string.call_photo_no_app
}

@StringRes
private fun modeName(mode: AudioMode): Int = when (mode) {
    AudioMode.Speaker -> R.string.audio_mode_speaker
    AudioMode.Earpiece -> R.string.audio_mode_earpiece
    AudioMode.ChatOnly -> R.string.audio_mode_chat_only
}
