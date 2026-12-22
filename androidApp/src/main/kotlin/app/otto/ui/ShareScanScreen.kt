package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.SavedCar
import app.otto.garage.ScanShare
import app.otto.garage.lastScanGuesses
import app.otto.garage.sharedScan
import app.otto.model.Units

@Composable
fun ShareScanScreen(
    car: SavedCar,
    units: Units,
    onMakePdf: suspend (PrintedScan) -> PdfOutcome,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var vin by rememberSaveable { mutableStateOf(false) }
    var guesses by rememberSaveable { mutableStateOf(false) }
    val page = remember(car, vin, guesses) { car.sharedScan(ScanShare(vin, guesses)) }?.let { printedScan(car, it, units) }
    SharePdfScreen(
        title = stringResource(R.string.share_scan),
        carName = car.name,
        intro = stringResource(R.string.share_scan_intro),
        makes = page?.let { { onMakePdf(it) } },
        onBack = onBack,
        modifier = modifier,
    ) {
        ListBlock(head = stringResource(R.string.share_scan_show)) {
            SwitchRow(stringResource(R.string.share_vin_switch), stringResource(R.string.share_scan_vin_help), vin, { vin = it })
            if (car.lastScanGuesses().isNotEmpty()) {
                Rule()
                SwitchRow(stringResource(R.string.share_scan_guess_switch), stringResource(R.string.share_scan_guess_help), guesses, { guesses = it })
            }
        }
        Block(head = stringResource(R.string.share_scan_mechanic_sees)) {
            if (page == null) BlockLine(stringResource(R.string.codes_not_scanned)) else PrintedScanPreview(page)
        }
    }
}
