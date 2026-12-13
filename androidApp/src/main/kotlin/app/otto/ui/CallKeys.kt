package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import app.otto.R
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode

enum class KeyLook { Plain, Selected, Call, HangUp }

@Composable
fun KeyDisc(icon: ImageVector, look: KeyLook, size: Dp, iconSize: Dp, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = OttoTheme.colors
    val (disc, ink) = when (look) {
        KeyLook.Plain -> colors.key to colors.ink
        KeyLook.Selected -> colors.ink to colors.onInk
        KeyLook.Call -> colors.call to colors.onCall
        KeyLook.HangUp -> colors.hangUp to colors.onHangUp
    }
    val ring = if (look == KeyLook.Plain) colors.bezel else Color.Transparent
    Box(
        modifier
            .size(size)
            .background(disc, OttoTheme.shapes.key)
            .border(OttoStroke.control, ring, OttoTheme.shapes.key),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(iconSize), tint = if (enabled) ink else colors.line)
    }
}

@Composable
fun CallKey(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    look: KeyLook = KeyLook.Plain,
    on: Boolean? = null,
    clickLabel: String? = null,
    enabled: Boolean = true,
    size: Dp = OttoSize.callKey,
    iconSize: Dp = OttoSize.callKeyIcon,
) {
    val press = if (on == null) {
        Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    } else {
        Modifier
            .toggleable(value = on, enabled = enabled, role = Role.Switch, onValueChange = { onClick() })
            .semantics { if (clickLabel != null) onClick(label = clickLabel) { onClick().let { true } } }
    }
    Column(modifier.then(press), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        KeyDisc(icon, if (on == true) KeyLook.Selected else look, size, iconSize, enabled = enabled)
        Text(
            label,
            style = OttoTheme.type.small.copy(lineHeight = 18.sp),
            color = if (enabled) OttoTheme.colors.muted else OttoTheme.colors.line,
        )
    }
}

@Composable
fun CallKeys(
    state: CallScreenState,
    onSwitch: (AudioMode) -> Unit,
    onMute: (Boolean) -> Unit,
    onHangUp: () -> Unit,
    onApp: () -> Unit,
    photoKey: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val over = state.call.over
    val alignedToHangUp = Modifier.padding(top = (OttoSize.hangUpKey - OttoSize.callKey) / 2)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(OttoSpace.gutter)) {
        Row(Modifier.fillMaxWidth()) {
            Cell {
                CallKey(
                    stringResource(R.string.call_mute),
                    OttoIcons.Mute,
                    onClick = { onMute(!state.muted) },
                    on = state.showsMuted,
                    enabled = state.mode.spoken && !over,
                )
            }
            Cell {
                CallKey(
                    stringResource(R.string.audio_mode_speaker),
                    OttoIcons.Speaker,
                    onClick = { onSwitch(state.speakerTap) },
                    on = state.mode == AudioMode.Speaker,
                    clickLabel = if (state.resumesOnTap) stringResource(R.string.call_resume) else null,
                    enabled = !over,
                )
            }
            Cell {
                CallKey(
                    stringResource(R.string.audio_mode_chat_only),
                    OttoIcons.Chat,
                    onClick = { onSwitch(state.chatTap) },
                    on = state.mode == AudioMode.ChatOnly,
                    enabled = !over,
                )
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Cell(alignedToHangUp) { if (!over) photoKey() }
            Cell {
                CallKey(
                    stringResource(if (over) R.string.close else R.string.hang_up),
                    OttoIcons.HangUp,
                    onClick = onHangUp,
                    look = KeyLook.HangUp,
                    size = OttoSize.hangUpKey,
                    iconSize = OttoSize.hangUpIcon,
                )
            }
            Cell(alignedToHangUp) { CallKey(stringResource(R.string.call_app), OttoIcons.Home, onClick = onApp) }
        }
    }
}

@Composable
private fun RowScope.Cell(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.weight(1f), contentAlignment = Alignment.TopCenter) { content() }
}
