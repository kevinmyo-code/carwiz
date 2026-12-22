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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.backend.AccountState
import app.otto.model.PrivacyPolicy
import app.otto.settings.Appearance
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme
import app.otto.voice.OttoVoice
import app.otto.voice.PastCalls

@Composable
fun SettingsScreen(
    appearance: Appearance,
    onChoose: (Appearance) -> Unit,
    voice: OttoVoice,
    voices: List<OttoVoice>,
    onChooseVoice: (OttoVoice) -> Unit,
    helpImprove: Boolean,
    onHelpImprove: (Boolean) -> Unit,
    recallAlerts: Boolean,
    onRecallAlerts: (Boolean) -> Unit,
    remembers: Boolean,
    onRemembers: (Boolean) -> Unit,
    onOpenMemory: () -> Unit,
    pastCalls: PastCalls,
    onPastCalls: () -> Unit,
    account: AccountView,
    accountActions: AccountActions,
    deleteData: DeleteData,
    deleteDataActions: DeleteDataActions,
    deleteUploads: DeleteUploads,
    deleteUploadsActions: DeleteDataActions,
    onReportIssue: () -> Unit,
    onNotices: () -> Unit,
    onTrialCode: (String) -> Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val links = LocalUriHandler.current
    var enteringCode by rememberSaveable { mutableStateOf(false) }
    val askForCode = remember { { enteringCode = true } }
    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = OttoSpace.section)) {
        TopBar(onBack)
        ScreenTitle(stringResource(R.string.settings), Modifier.onSevenTaps(askForCode))
        Column(Modifier.padding(horizontal = OttoSpace.row), verticalArrangement = Arrangement.spacedBy(OttoSpace.apart)) {
            AccountBlock(account, accountActions)
            ListBlock { PastCallsRow(pastCalls, onPastCalls) }
            ListBlock(head = stringResource(R.string.appearance)) {
                Column(Modifier.selectableGroup()) {
                    Ruled(Appearance.entries) { option ->
                        AppearanceRow(option, selected = option == appearance, onClick = { onChoose(option) })
                    }
                }
            }
            if (voices.isNotEmpty()) {
                ListBlock(head = stringResource(R.string.voice)) {
                    Column(Modifier.selectableGroup()) {
                        Ruled(voices) { option ->
                            VoiceRow(option, selected = option == voice, onClick = { onChooseVoice(option) })
                        }
                    }
                }
            }
            ListBlock(head = stringResource(R.string.settings_calls)) {
                SwitchRow(stringResource(R.string.help_improve), stringResource(R.string.help_improve_about), helpImprove, onHelpImprove)
            }
            ListBlock(head = stringResource(R.string.settings_notifications)) {
                SwitchRow(stringResource(R.string.recall_alerts), stringResource(R.string.recall_alerts_about), recallAlerts, onRecallAlerts)
            }
            ListBlock(head = stringResource(R.string.settings_data)) {
                SwitchRow(stringResource(R.string.remember_calls), stringResource(R.string.remember_calls_about), remembers, onRemembers)
                Rule()
                OpenRow(stringResource(R.string.memory_open), onOpenMemory)
                Rule()
                Column(Modifier.padding(top = OttoSpace.row, bottom = OttoSpace.gutter), verticalArrangement = Arrangement.spacedBy(OttoSpace.gutter)) {
                    DeleteChoice(stringResource(R.string.delete_my_data_about), stringResource(R.string.delete_my_data), deleteDataActions.onAsk)
                    DeleteChoice(stringResource(R.string.delete_uploads_about), stringResource(R.string.delete_uploads), deleteUploadsActions.onAsk)
                }
            }
            ListBlock(head = stringResource(R.string.settings_help)) {
                OpenRow(stringResource(R.string.report_issue), onReportIssue)
            }
            ListBlock(head = stringResource(R.string.settings_about)) {
                OpenRow(stringResource(R.string.privacy_policy)) { links.openUri(PrivacyPolicy.LINK) }
                Rule()
                OpenRow(stringResource(R.string.notices), onNotices)
            }
        }
    }
    DeleteAccountSheet(account.delete, accountActions.delete)
    DeleteDataSheet(deleteData, deleteDataActions)
    DeleteUploadsSheet(deleteUploads, deleteUploadsActions)
    if (enteringCode) TrialCodeSheet(onTrialCode, onDismiss = { enteringCode = false })
}

@Composable
private fun OpenRow(name: String, onOpen: () -> Unit) {
    ListRow(onOpen) {
        Text(name, Modifier.weight(1f), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        Icon(OttoIcons.ChevronRight, contentDescription = null, tint = OttoTheme.colors.muted)
    }
}

@Composable
fun DeleteChoice(about: String, action: String, onAsk: () -> Unit, enabled: Boolean = true) {
    Column(verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Muted(about)
        SecondButton(action, onAsk, enabled = enabled)
    }
}

@Composable
private fun AppearanceRow(option: Appearance, selected: Boolean, onClick: () -> Unit) {
    val (name, about) = appearanceText(option)
    ChoiceRow(stringResource(name), stringResource(about), selected, onClick)
}

@Composable
private fun VoiceRow(option: OttoVoice, selected: Boolean, onClick: () -> Unit) {
    val (name, about) = voiceText(option)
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

private fun voiceText(option: OttoVoice): Pair<Int, Int> = when (option) {
    OttoVoice.Standard -> R.string.voice_standard to R.string.voice_standard_about
    OttoVoice.Singaporean -> R.string.voice_singaporean to R.string.voice_singaporean_about
}

@PreviewLightDark
@Composable
private fun SettingsPreview() {
    OttoTheme {
        SettingsScreen(
            Appearance.FollowSystem,
            onChoose = {},
            voice = OttoVoice.Standard,
            voices = OttoVoice.entries,
            onChooseVoice = {},
            helpImprove = true,
            onHelpImprove = {},
            recallAlerts = true,
            onRecallAlerts = {},
            remembers = true,
            onRemembers = {},
            onOpenMemory = {},
            pastCalls = PastCalls.Kept(emptyList()),
            onPastCalls = {},
            account = AccountView(AccountState.SignedOut),
            accountActions = AccountActions(onSignIn = {}, onSignOut = {}, onAddToAccount = {}, delete = DeleteDataActions(onAsk = {}, onDelete = {}, onClose = {})),
            deleteData = DeleteData.Closed,
            deleteDataActions = DeleteDataActions(onAsk = {}, onDelete = {}, onClose = {}),
            deleteUploads = DeleteUploads.Closed,
            deleteUploadsActions = DeleteDataActions(onAsk = {}, onDelete = {}, onClose = {}),
            onReportIssue = {},
            onNotices = {},
            onTrialCode = { false },
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
