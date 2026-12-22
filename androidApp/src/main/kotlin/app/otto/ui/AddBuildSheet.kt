package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.otto.R
import app.otto.garage.SheetCheck
import app.otto.model.FactoryOption
import app.otto.model.PrintedSheet
import app.otto.model.Vin
import app.otto.model.printedSheet
import app.otto.photo.PhotoTextProblem
import app.otto.photo.PhotoTextReader
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

private const val MOST_PASTED_CHARS = 50_000
private const val VIN_CHARS_SHOWN = 4

private val SheetSaver = listSaver<PrintedSheet?, String>(
    save = { sheet -> sheet?.let { listOf(it.vin?.value.orEmpty(), it.leftOut.toString()) + it.options.flatMap { option -> listOf(option.code.orEmpty(), option.name) } }.orEmpty() },
    restore = { saved ->
        val options = saved.drop(2).chunked(2).mapNotNull { (code, name) -> FactoryOption.of(code, name) }
        PrintedSheet(options, Vin.parse(saved[0]), saved[1].toInt())
    },
)

@Composable
fun AddBuildSheet(actions: BuildSheetActions, onDismiss: () -> Unit, reader: PhotoTextReader = rememberPhotoTextReader()) {
    var pasted by rememberSaveable { mutableStateOf("") }
    var problem by rememberSaveable { mutableStateOf<PhotoTextProblem?>(null) }
    var found by rememberSaveable(stateSaver = SheetSaver) { mutableStateOf<PrintedSheet?>(null) }
    val read = { lines: List<String>, trouble: PhotoTextProblem? ->
        val sheet = printedSheet(lines)
        found = sheet.takeIf { it.options.isNotEmpty() }
        problem = if (found == null) trouble ?: PhotoTextProblem.NothingFound else null
    }
    val photos = rememberTextPhotos(reader) { read(it.lines, it.problem) }
    when (val sheet = found) {
        null -> GiveSheet(
            pasted,
            onPaste = {
                pasted = it.take(MOST_PASTED_CHARS)
                problem = null
            },
            photos,
            problem,
            onRead = { read(listOf(pasted), null) },
            onDismiss,
        )
        else -> ReviewSheet(
            sheet,
            actions.check(sheet),
            onRemove = { found = sheet.copy(options = sheet.options - it) },
            onSave = {
                actions.onSave(it)
                onDismiss()
            },
            onDismiss,
        )
    }
}

@Composable
private fun GiveSheet(pasted: String, onPaste: (String) -> Unit, photos: TextPhotos, problem: PhotoTextProblem?, onRead: () -> Unit, onDismiss: () -> Unit) {
    Sheet(
        title = stringResource(R.string.sheet_add),
        onDismiss = onDismiss,
        buttons = {
            SecondButton(stringResource(R.string.cancel), onDismiss, Modifier.weight(1f))
            MainButton(stringResource(R.string.sheet_read), onRead, Modifier.weight(1f), enabled = pasted.isNotBlank() && !photos.reading)
        },
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OttoSpace.apart), verticalArrangement = Arrangement.spacedBy(OttoSpace.apart)) {
            photos.picks.onCamera?.let { SecondButton(stringResource(R.string.sheet_photo), it, enabled = !photos.reading) }
            SecondButton(stringResource(R.string.sheet_gallery), photos.picks.onGallery, enabled = !photos.reading)
        }
        val line = if (photos.reading) R.string.sheet_reading else problem?.words(nothingFound = R.string.sheet_none)
        line?.let { Text(stringResource(it), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = OttoTheme.type.body, color = OttoTheme.colors.ink) }
        Field(
            pasted,
            onPaste,
            Modifier.heightIn(max = OttoSize.pasteBox),
            label = stringResource(R.string.sheet_paste),
            singleLine = false,
        )
    }
}

@Composable
private fun ReviewSheet(sheet: PrintedSheet, check: SheetCheck, onRemove: (FactoryOption) -> Unit, onSave: (PrintedSheet) -> Unit, onDismiss: () -> Unit) {
    Sheet(
        title = stringResource(R.string.sheet_review),
        onDismiss = onDismiss,
        buttons = {
            SecondButton(stringResource(R.string.cancel), onDismiss, Modifier.weight(1f))
            if (check is SheetCheck.AnotherCar) {
                MainButton(stringResource(R.string.sheet_save_anyway), { onSave(sheet.copy(vin = null)) }, Modifier.weight(1f))
            } else {
                MainButton(stringResource(R.string.save), { onSave(sheet) }, Modifier.weight(1f), enabled = check == SheetCheck.Fits)
            }
        },
    ) {
        if (check is SheetCheck.AnotherCar) {
            val warning = stringResource(R.string.sheet_another_car, check.sheet.lastChars(), check.car.lastChars())
            Text(warning, style = OttoTheme.type.lead, color = OttoTheme.colors.ink)
        }
        Muted(stringResource(R.string.sheet_review_help))
        Column {
            sheet.options.forEach { option ->
                OptionRow(option) {
                    IconButton(onClick = { onRemove(option) }, modifier = Modifier.size(OttoSize.touch)) {
                        Icon(OttoIcons.Close, contentDescription = stringResource(R.string.sheet_remove_option, option.name), tint = OttoTheme.colors.ink)
                    }
                }
            }
        }
        if (sheet.leftOut > 0) Muted(stringResource(R.string.sheet_left_out, sheet.leftOut))
    }
}

private fun Vin.lastChars(): String = value.takeLast(VIN_CHARS_SHOWN)
