package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.settings.Appearance
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme
import app.otto.voice.DirectBrain
import app.otto.voice.PastCalls

@Composable
fun SettingsScreen(
    appearance: Appearance,
    onChoose: (Appearance) -> Unit,
    helpImprove: Boolean,
    onHelpImprove: (Boolean) -> Unit,
    remembers: Boolean,
    onRemembers: (Boolean) -> Unit,
    directVoice: DirectVoiceChoice?,
    onOpenMemory: () -> Unit,
    pastCalls: PastCalls,
    onPastCalls: () -> Unit,
    deleteData: DeleteData,
    deleteDataActions: DeleteDataActions,
    deleteUploads: DeleteUploads,
    deleteUploadsActions: DeleteDataActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        TopBar(onBack) {
            Text(stringResource(R.string.settings), style = OttoTheme.type.title, color = OttoTheme.colors.ink)
        }
        PastCallsRow(pastCalls, onPastCalls, Modifier.padding(top = OttoSpace.near))
        Section(Modifier.padding(horizontal = OttoSpace.gutter).padding(top = OttoSpace.section)) {
            SectionTitle(stringResource(R.string.appearance))
            Column(Modifier.selectableGroup()) {
                Appearance.entries.forEach { option ->
                    AppearanceRow(option, selected = option == appearance, onClick = { onChoose(option) })
                }
            }
        }
        Section(Modifier.padding(horizontal = OttoSpace.gutter).padding(top = OttoSpace.section)) {
            SectionTitle(stringResource(R.string.settings_calls))
            SwitchRow(stringResource(R.string.help_improve), stringResource(R.string.help_improve_about), helpImprove, onHelpImprove)
            directVoice?.let { DirectVoiceRows(it) }
        }
        Section(Modifier.padding(horizontal = OttoSpace.gutter).padding(top = OttoSpace.section, bottom = OttoSpace.gutter)) {
            SectionTitle(stringResource(R.string.settings_data))
            SwitchRow(stringResource(R.string.remember_calls), stringResource(R.string.remember_calls_about), remembers, onRemembers)
            SecondButton(stringResource(R.string.memory_open), onOpenMemory, Modifier.fillMaxWidth())
            Muted(stringResource(R.string.delete_my_data_about))
            SecondButton(stringResource(R.string.delete_my_data), deleteDataActions.onAsk, Modifier.fillMaxWidth())
            Muted(stringResource(R.string.delete_uploads_about))
            SecondButton(stringResource(R.string.delete_uploads), deleteUploadsActions.onAsk, Modifier.fillMaxWidth())
        }
    }
    DeleteDataSheet(deleteData, deleteDataActions)
    DeleteUploadsSheet(deleteUploads, deleteUploadsActions)
}

@Composable
private fun DirectVoiceRows(choice: DirectVoiceChoice) {
    SwitchRow(stringResource(R.string.direct_voice), stringResource(R.string.direct_voice_about), choice.on, choice.onChoose)
    if (!choice.on) return
    Column(Modifier.selectableGroup()) {
        DirectBrain.entries.forEach { brain ->
            val (name, about) = brainText(brain)
            ChoiceRow(stringResource(name), stringResource(about), selected = brain == choice.brain, onClick = { choice.onChooseBrain(brain) })
        }
    }
}

private fun brainText(brain: DirectBrain): Pair<Int, Int> = when (brain) {
    DirectBrain.GeminiOnVertex -> R.string.direct_brain_vertex to R.string.direct_brain_vertex_about
    DirectBrain.GemmaOnBedrock -> R.string.direct_brain_bedrock to R.string.direct_brain_bedrock_about
}

@Composable
private fun AppearanceRow(option: Appearance, selected: Boolean, onClick: () -> Unit) {
    val (name, about) = appearanceText(option)
    ChoiceRow(stringResource(name), stringResource(about), selected, onClick)
}

@Composable
private fun ChoiceRow(name: String, about: String, selected: Boolean, onClick: () -> Unit) {
    Column(Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick)) {
        HorizontalDivider(thickness = OttoStroke.rule, color = OttoTheme.colors.quiet)
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = OttoSize.settingRow).padding(vertical = OttoSpace.row),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(OttoSpace.row),
        ) {
            Column(Modifier.weight(1f)) {
                Text(name, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
                Muted(about)
            }
            if (selected) {
                Icon(OttoIcons.Check, contentDescription = null, modifier = Modifier.size(OttoSize.check), tint = OttoTheme.colors.ink)
            } else {
                Spacer(Modifier.size(OttoSize.check))
            }
        }
    }
}

private fun appearanceText(option: Appearance): Pair<Int, Int> = when (option) {
    Appearance.FollowSystem -> R.string.appearance_follow_system to R.string.appearance_follow_system_about
    Appearance.Dark -> R.string.appearance_dark to R.string.appearance_dark_about
    Appearance.Light -> R.string.appearance_light to R.string.appearance_light_about
}

@PreviewLightDark
@Composable
private fun SettingsPreview() {
    OttoTheme {
        SettingsScreen(
            Appearance.FollowSystem,
            onChoose = {},
            helpImprove = true,
            onHelpImprove = {},
            remembers = true,
            onRemembers = {},
            directVoice = DirectVoiceChoice(on = true, brain = DirectBrain.GeminiOnVertex, onChoose = {}, onChooseBrain = {}),
            onOpenMemory = {},
            pastCalls = PastCalls.Kept(emptyList()),
            onPastCalls = {},
            deleteData = DeleteData.Closed,
            deleteDataActions = DeleteDataActions(onAsk = {}, onDelete = {}, onClose = {}),
            deleteUploads = DeleteUploads.Closed,
            deleteUploadsActions = DeleteDataActions(onAsk = {}, onDelete = {}, onClose = {}),
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
