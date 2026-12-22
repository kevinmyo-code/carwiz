package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import app.otto.R
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.AudioMode
import app.otto.voice.ShowChat
import app.otto.voice.SwitchToVoice

const val OFF_KEY_ALPHA = 0.5f
private const val LARGEST_LABEL_SCALE = 1.2f
private val SMALLEST_LABEL = 10.sp

@Composable
fun KeyDisc(icon: ImageVector, on: Boolean, size: Dp, iconSize: Dp, modifier: Modifier = Modifier) {
    val colors = OttoTheme.colors
    Box(
        modifier
            .size(size)
            .background(if (on) colors.onCall else colors.callKey, OttoTheme.shapes.key),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(iconSize), tint = if (on) colors.call else colors.onCall)
    }
}

@Composable
fun CallKey(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    on: Boolean? = null,
    clickLabel: String? = null,
    enabled: Boolean = true,
) {
    val press = if (on == null) {
        Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    } else {
        Modifier
            .toggleable(value = on, enabled = enabled, role = Role.Switch, onValueChange = { onClick() })
            .semantics { if (clickLabel != null) onClick(label = clickLabel) { onClick().let { true } } }
    }
    Column(
        modifier.then(press).alpha(if (enabled) 1f else OFF_KEY_ALPHA),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(OttoSpace.near),
    ) {
        KeyDisc(icon, on == true, OttoSize.callKey, OttoSize.callKeyIcon)
        KeyLabel(label)
    }
}

@Composable
private fun KeyLabel(text: String) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(LARGEST_LABEL_SCALE))) {
        FittedLine(text, OttoTheme.type.small.copy(color = OttoTheme.colors.onCall), SMALLEST_LABEL)
    }
}

@Composable
fun CallKeys(
    state: CallScreenState,
    onSwitch: (AudioMode) -> Unit,
    onChat: (Boolean) -> Unit,
    onMute: (Boolean) -> Unit,
    onApp: () -> Unit,
    photoKey: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val over = state.call.over
    Row(modifier.fillMaxWidth()) {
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
                stringResource(R.string.call_chat),
                OttoIcons.Chat,
                onClick = {
                    when (val tap = state.chatTap) {
                        is SwitchToVoice -> onSwitch(tap.mode)
                        is ShowChat -> onChat(tap.open)
                    }
                },
                on = state.chatShown,
                enabled = !over,
            )
        }
        Cell { if (!over) photoKey() }
        Cell { CallKey(stringResource(R.string.call_app), OttoIcons.Home, onClick = onApp) }
    }
}

@Composable
private fun RowScope.Cell(content: @Composable () -> Unit) {
    Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) { content() }
}
