package app.otto.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.garage.BuildSheet
import app.otto.garage.SheetCheck
import app.otto.model.FactoryOption
import app.otto.model.PrintedSheet
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

private const val FIRST_OPTIONS = 4

class BuildSheetActions(val synced: Boolean, val check: (PrintedSheet) -> SheetCheck, val onSave: (PrintedSheet) -> Unit, val onRemove: () -> Unit)

enum class OptionsSheet { Add, All, AskToRemove }

@Composable
fun FactoryOptionsSection(sheet: BuildSheet?, onOpen: (OptionsSheet) -> Unit, modifier: Modifier = Modifier) {
    val head = stringResource(R.string.sheet_card)
    if (sheet == null) {
        Block(modifier, head = head, spacing = OttoSpace.row) {
            Text(stringResource(R.string.sheet_add_help), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
            SecondButton(stringResource(R.string.sheet_add), { onOpen(OptionsSheet.Add) })
        }
    } else {
        ListBlock(modifier, head = head) {
            OptionRows(sheet.options.take(FIRST_OPTIONS))
            Rule()
            Muted(stringResource(R.string.sheet_as_built), Modifier.padding(top = OttoSpace.near))
            if (sheet.options.size > FIRST_OPTIONS) {
                QuietButton(stringResource(R.string.sheet_see_all, sheet.options.size), { onOpen(OptionsSheet.All) }, Modifier.wordsAtStart())
            } else {
                QuietButton(stringResource(R.string.sheet_remove), { onOpen(OptionsSheet.AskToRemove) }, Modifier.wordsAtStart())
            }
        }
    }
}

@Composable
fun FactoryOptionsSheets(open: OptionsSheet?, sheet: BuildSheet?, actions: BuildSheetActions, onOpen: (OptionsSheet?) -> Unit) {
    val close = { onOpen(null) }
    when (open) {
        null -> Unit
        OptionsSheet.Add -> AddBuildSheet(actions, onDismiss = close)
        OptionsSheet.All -> sheet?.let { AllOptionsSheet(it, onRemove = { onOpen(OptionsSheet.AskToRemove) }, onDismiss = close) }
        OptionsSheet.AskToRemove -> DeleteSheet(
            title = stringResource(R.string.sheet_remove_ask),
            body = stringResource(R.string.sheet_remove_body),
            secondBody = stringResource(R.string.delete_on_all_phones).takeIf { actions.synced },
            onDelete = {
                close()
                actions.onRemove()
            },
            onDismiss = close,
        )
    }
}

@Composable
fun OptionRow(option: FactoryOption, trailing: @Composable RowScope.() -> Unit = {}) {
    Rule()
    BlockRow(tallest = OttoSize.touch) {
        Row(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
            Text(option.name, Modifier.weight(1f).padding(end = OttoSpace.row), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
            option.code?.let { Text(it, style = OttoTheme.type.heading, color = OttoTheme.colors.ink) }
        }
        trailing()
    }
}

@Composable
private fun OptionRows(options: List<FactoryOption>) = options.forEach { OptionRow(it) }

@Composable
private fun AllOptionsSheet(sheet: BuildSheet, onRemove: () -> Unit, onDismiss: () -> Unit) {
    Sheet(
        title = stringResource(R.string.sheet_card),
        onDismiss = onDismiss,
        buttons = { MainButton(stringResource(R.string.close), onDismiss, Modifier.fillMaxWidth()) },
    ) {
        Muted(stringResource(R.string.sheet_as_built))
        Column { OptionRows(sheet.options) }
        QuietButton(stringResource(R.string.sheet_remove), onRemove, Modifier.wordsAtStart())
    }
}

@PreviewLightDark
@Composable
private fun FactoryOptionsPreview() {
    OttoTheme { FactoryOptionsSection(sheet = null, onOpen = {}) }
}
