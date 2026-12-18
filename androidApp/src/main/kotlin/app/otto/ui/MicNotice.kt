package app.otto.ui

import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.voice.MicAccess

@Composable
fun MicNotice(access: MicAccess, onOpenAppSettings: () -> Unit, modifier: Modifier = Modifier) {
    val howToAllow = when (access) {
        MicAccess.Allowed -> return
        MicAccess.AskAgain -> R.string.call_mic_ask_again
        MicAccess.InSettings -> R.string.call_mic_in_settings
    }
    val settings: (@Composable FlowRowScope.() -> Unit)? =
        if (access == MicAccess.InSettings) ({ SecondButton(stringResource(R.string.app_settings), onOpenAppSettings) }) else null
    Banner(stringResource(R.string.call_mic_off), modifier, line = stringResource(howToAllow), actions = settings)
}
