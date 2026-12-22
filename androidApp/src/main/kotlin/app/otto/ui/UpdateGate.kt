package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.graph.UpdateNeed
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun UpdateGate(need: UpdateNeed?, onUpdate: () -> Unit, onNotNow: () -> Unit, app: @Composable () -> Unit) {
    if (need == UpdateNeed.Required) {
        UpdateScreen(onUpdate)
    } else {
        app()
        if (need == UpdateNeed.Recommended) UpdateSheet(onUpdate, onNotNow)
    }
}

@Composable
private fun UpdateScreen(onUpdate: () -> Unit) {
    Column(Modifier.fillMaxSize().background(OttoTheme.colors.page).safeDrawingPadding()) {
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.near),
        ) {
            Text(stringResource(R.string.first_run_label), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
            Text(stringResource(R.string.update_required_title), Modifier.semantics { heading() }, style = OttoTheme.type.state, color = OttoTheme.colors.ink)
            Text(stringResource(R.string.update_required_line), style = OttoTheme.type.lead, color = OttoTheme.colors.muted)
        }
        Foot {
            CompositionLocalProvider(LocalButtonHeight provides OttoSize.footButton) {
                MainButton(stringResource(R.string.update_now), onUpdate, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun UpdateSheet(onUpdate: () -> Unit, onNotNow: () -> Unit) {
    Sheet(
        title = stringResource(R.string.update_ready_title),
        onDismiss = onNotNow,
        buttons = {
            SecondButton(stringResource(R.string.not_now), onNotNow, Modifier.weight(1f))
            MainButton(stringResource(R.string.update_now), onUpdate, Modifier.weight(1f))
        },
    ) {
        Text(stringResource(R.string.update_ready_line), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
    }
}

@PreviewLightDark
@Composable
private fun UpdateRequiredPreview() {
    OttoTheme {
        UpdateGate(UpdateNeed.Required, onUpdate = {}, onNotNow = {}) {}
    }
}
