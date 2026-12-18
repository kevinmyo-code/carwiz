package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import app.otto.voice.DirectStack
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
    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = OttoSpace.section)) {
        TopBar(onBack)
        ScreenTitle(stringResource(R.string.settings))
        Column(Modifier.padding(horizontal = OttoSpace.row), verticalArrangement = Arrangement.spacedBy(OttoSpace.apart)) {
            ListBlock { PastCallsRow(pastCalls, onPastCalls) }
            ListBlock(head = stringResource(R.string.appearance)) {
                Column(Modifier.selectableGroup()) {
                    Ruled(Appearance.entries) { option ->
                        AppearanceRow(option, selected = option == appearance, onClick = { onChoose(option) })
                    }
                }
            }
            ListBlock(head = stringResource(R.string.settings_calls)) {
                SwitchRow(stringResource(R.string.help_improve), stringResource(R.string.help_improve_about), helpImprove, onHelpImprove)
                directVoice?.let { DirectVoiceRows(it) }
            }
            ListBlock(head = stringResource(R.string.settings_data)) {
                SwitchRow(stringResource(R.string.remember_calls), stringResource(R.string.remember_calls_about), remembers, onRemembers)
                Rule()
                OpenMemoryRow(onOpenMemory)
                Rule()
                Column(Modifier.padding(top = OttoSpace.row, bottom = OttoSpace.gutter), verticalArrangement = Arrangement.spacedBy(OttoSpace.gutter)) {
                    DeleteChoice(stringResource(R.string.delete_my_data_about), stringResource(R.string.delete_my_data), deleteDataActions.onAsk)
                    DeleteChoice(stringResource(R.string.delete_uploads_about), stringResource(R.string.delete_uploads), deleteUploadsActions.onAsk)
                }
            }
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
        DirectStack.entries.forEach { stack ->
            val (name, about) = stackText(stack)
            ChoiceRow(stringResource(name), stringResource(about), selected = stack == choice.stack, onClick = { choice.onChooseStack(stack) })
        }
    }
}

private fun stackText(stack: DirectStack): Pair<Int, Int> = when (stack) {
    DirectStack.AllGemini -> R.string.direct_stack_all_gemini to R.string.direct_stack_all_gemini_about
    DirectStack.GeminiWithCartesia -> R.string.direct_stack_gemini_cartesia to R.string.direct_stack_gemini_cartesia_about
    DirectStack.GemmaWithCartesia -> R.string.direct_stack_gemma_cartesia to R.string.direct_stack_gemma_cartesia_about
    DirectStack.GemmaWithGeminiVoice -> R.string.direct_stack_gemma_gemini_voice to R.string.direct_stack_gemma_gemini_voice_about
}

@Composable
private fun OpenMemoryRow(onOpen: () -> Unit) {
    ListRow(onOpen) {
        Text(stringResource(R.string.memory_open), Modifier.weight(1f), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        Icon(OttoIcons.ChevronRight, contentDescription = null, tint = OttoTheme.colors.muted)
    }
}

@Composable
private fun DeleteChoice(about: String, action: String, onAsk: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Muted(about)
        SecondButton(action, onAsk)
    }
}

@Composable
private fun AppearanceRow(option: Appearance, selected: Boolean, onClick: () -> Unit) {
    val (name, about) = appearanceText(option)
    ChoiceRow(stringResource(name), stringResource(about), selected, onClick)
}

@Composable
private fun ChoiceRow(name: String, about: String, selected: Boolean, onClick: () -> Unit) {
    BlockRow(Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick), tallest = OttoSize.settingRow) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
            Text(name, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
            Muted(about)
        }
        RadioRing(selected)
    }
}

@Composable
private fun RadioRing(on: Boolean) {
    Box(Modifier.size(OttoSize.radio).border(if (on) OttoSize.radioOn else OttoStroke.ring, OttoTheme.colors.ink, OttoTheme.shapes.key))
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
            onOpenMemory = {},
            directVoice = DirectVoiceChoice(on = true, stack = DirectStack.AllGemini, onChoose = {}, onChooseStack = {}),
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
