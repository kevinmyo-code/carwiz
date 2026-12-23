package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun FirstRunScreen(
    onCall: () -> Unit,
    onChat: () -> Unit,
    onAddCar: () -> Unit,
    onSettings: () -> Unit,
    onShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WhenShown(onShown)
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = OttoSize.topBar).padding(start = OttoSpace.section, end = OttoSize.backInset),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.first_run_label), Modifier.weight(1f), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
            IconButton(onClick = onSettings) {
                Icon(OttoIcons.Settings, contentDescription = stringResource(R.string.settings), tint = OttoTheme.colors.ink)
            }
        }
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = OttoSpace.section, vertical = OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.near),
        ) {
            Text(stringResource(R.string.first_run_title), style = OttoTheme.type.state, color = OttoTheme.colors.ink)
            Text(stringResource(R.string.first_run_line), style = OttoTheme.type.lead, color = OttoTheme.colors.muted)
        }
        Foot {
            Text(stringResource(R.string.first_run_with_otto), Modifier.padding(horizontal = OttoSpace.row), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
            Spacer(Modifier.height(OttoSpace.near))
            CallPill(stringResource(R.string.call_otto), about = null, onCall)
            Spacer(Modifier.height(OttoSpace.near))
            Muted(stringResource(R.string.first_run_transcripts), Modifier.padding(horizontal = OttoSpace.row))
            Spacer(Modifier.height(OttoSpace.row))
            CompositionLocalProvider(LocalButtonHeight provides OttoSize.footButton) {
                SecondButton(stringResource(R.string.first_run_chat), onChat, Modifier.fillMaxWidth())
            }
            QuietButton(stringResource(R.string.first_run_add_car), onAddCar, Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@PreviewLightDark
@Composable
private fun FirstRunPreview() {
    OttoTheme {
        FirstRunScreen(onCall = {}, onChat = {}, onAddCar = {}, onSettings = {}, onShown = {}, modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page))
    }
}
