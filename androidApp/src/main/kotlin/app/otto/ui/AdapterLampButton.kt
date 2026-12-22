package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.garage.AdapterLamp
import app.otto.theme.OttoMotion
import app.otto.theme.OttoSize
import app.otto.theme.OttoTheme

@Composable
fun AdapterLampButton(lamp: AdapterLamp, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier) {
        Box { if (LocalReducedMotion.current) StillKey(lamp) else MovingKey(lamp) }
    }
}

@Composable
private fun BoxScope.StillKey(lamp: AdapterLamp) {
    val colors = OttoTheme.colors
    val color = if (lamp == AdapterLamp.Connected) colors.ink else colors.muted
    Icon(OttoIcons.Link, contentDescription = stringResource(lampWords(lamp)), tint = color)
    if (lamp == AdapterLamp.Connected || lamp == AdapterLamp.Waiting) KeyLamp(color)
}

@Composable
private fun BoxScope.MovingKey(lamp: AdapterLamp) {
    val colors = OttoTheme.colors
    val words = stringResource(lampWords(lamp))
    val link = rememberLinkMark()
    val signal = rememberAdapterSignal(searches = lamp == AdapterLamp.Waiting)
    val connected by animateFloatAsState(
        if (lamp == AdapterLamp.Connected) 1f else 0f,
        (if (lamp == AdapterLamp.Connected) OttoMotion.arrive else OttoMotion.leave).spec(),
        label = "connected",
    )
    Spacer(
        Modifier
            .size(OttoSize.icon)
            .semantics {
                contentDescription = words
                role = Role.Image
            }
            .drawBehind { with(link) { drawLink(lerp(colors.muted, colors.ink, connected), signal) } },
    )
    KeyLamp(colors.ink, Modifier.graphicsLayer { alpha = connected })
}

@Composable
private fun BoxScope.KeyLamp(color: Color, modifier: Modifier = Modifier) = Lamp(color, modifier.align(Alignment.TopStart).offset(x = LAMP_NUDGE, y = LAMP_NUDGE))

@StringRes
private fun lampWords(lamp: AdapterLamp): Int = when (lamp) {
    AdapterLamp.Connected -> R.string.adapter_lamp_connected
    AdapterLamp.Waiting -> R.string.adapter_lamp_waiting
    AdapterLamp.NoAdapter -> R.string.adapter_lamp_none
    AdapterLamp.Stopped -> R.string.adapter_lamp_stopped
}

private val LAMP_NUDGE = (-2).dp
