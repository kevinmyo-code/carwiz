package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import app.otto.R
import app.otto.model.printedVin
import app.otto.photo.PhotoTextProblem
import app.otto.photo.PhotoTextReader
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

private val VIN_KEYS = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, keyboardType = KeyboardType.Ascii)

@Composable
fun VinField(
    value: String,
    onValueChange: (String) -> Unit,
    help: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.detail_vin),
    reader: PhotoTextReader = rememberPhotoTextReader(),
) {
    var scanned by rememberSaveable { mutableStateOf<String?>(null) }
    var problem by rememberSaveable { mutableStateOf<PhotoTextProblem?>(null) }
    val photos = rememberTextPhotos(reader) { read ->
        val vin = printedVin(read.lines)?.value
        problem = if (vin == null) read.problem ?: PhotoTextProblem.NothingFound else null
        if (vin != null) {
            scanned = vin
            onValueChange(vin)
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Field(
            value,
            {
                problem = null
                onValueChange(it)
            },
            label = label,
            isError = isError,
            help = help,
            textStyle = OttoTheme.type.code,
            keyboardOptions = VIN_KEYS,
        )
        photos.picks.onCamera?.let { onCamera ->
            SecondButton(stringResource(if (photos.reading) R.string.vin_scanning else R.string.vin_scan), onCamera, enabled = !photos.reading)
            val line = problem?.words(nothingFound = R.string.vin_scan_not_found, cameraRefused = R.string.vin_scan_refused) ?: if (value == scanned) R.string.vin_scan_found else R.string.vin_scan_help
            Muted(stringResource(line), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
}
