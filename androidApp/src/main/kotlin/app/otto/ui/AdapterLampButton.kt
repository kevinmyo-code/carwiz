package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.garage.AdapterLamp
import app.otto.theme.OttoTheme

@Composable
fun AdapterLampButton(lamp: AdapterLamp, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val look = lampLook(lamp)
    IconButton(onClick = onClick, modifier = modifier) {
        Box {
            Icon(OttoIcons.Link, contentDescription = stringResource(look.words), tint = look.icon)
            look.lamp?.let { Lamp(it, Modifier.align(Alignment.TopStart).offset(x = LAMP_NUDGE, y = LAMP_NUDGE)) }
        }
    }
}

private class LampLook(@StringRes val words: Int, val icon: Color, val lamp: Color?)

@Composable
private fun lampLook(lamp: AdapterLamp): LampLook {
    val colors = OttoTheme.colors
    return when (lamp) {
        AdapterLamp.Connected -> LampLook(R.string.adapter_lamp_connected, colors.ink, colors.ink)
        AdapterLamp.Waiting -> LampLook(R.string.adapter_lamp_waiting, colors.muted, colors.muted)
        AdapterLamp.NoAdapter -> LampLook(R.string.adapter_lamp_none, colors.muted, lamp = null)
        AdapterLamp.Stopped -> LampLook(R.string.adapter_lamp_stopped, colors.muted, lamp = null)
    }
}

private val LAMP_NUDGE = (-2).dp
