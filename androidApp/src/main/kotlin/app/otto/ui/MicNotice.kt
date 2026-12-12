package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.voice.MicAccess

@Composable
fun MicNotice(access: MicAccess, onOpenAppSettings: () -> Unit, modifier: Modifier = Modifier) {
    val howToAllow = when (access) {
        MicAccess.Allowed -> return
        MicAccess.AskAgain -> R.string.call_mic_ask_again
        MicAccess.InSettings -> R.string.call_mic_in_settings
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Muted(stringResource(R.string.call_mic_off))
        Muted(stringResource(howToAllow))
        if (access == MicAccess.InSettings) SecondButton(stringResource(R.string.app_settings), onOpenAppSettings)
    }
}
