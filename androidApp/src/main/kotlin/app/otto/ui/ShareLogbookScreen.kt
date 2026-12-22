package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.garage.LogbookShare
import app.otto.garage.SavedCar
import app.otto.garage.sharedLogbook
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.theme.OttoTheme

@Composable
fun ShareLogbookScreen(
    car: SavedCar,
    units: Units,
    onMakePdf: suspend (PrintedLogbook) -> PdfOutcome,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var vin by rememberSaveable { mutableStateOf(false) }
    var details by rememberSaveable { mutableStateOf(false) }
    var codes by rememberSaveable { mutableStateOf(false) }
    val shared = remember(car, vin, details, codes) { car.sharedLogbook(LogbookShare(vin, details, codes)) }
    val page = printedLogbook(car, shared, units)
    SharePdfScreen(
        title = stringResource(R.string.share_logbook),
        carName = car.name,
        intro = stringResource(R.string.share_intro),
        makes = if (shared.rows.isEmpty()) null else ({ onMakePdf(page) }),
        onBack = onBack,
        modifier = modifier,
    ) {
        ListBlock(head = stringResource(R.string.share_show)) {
            SwitchRow(stringResource(R.string.share_vin_switch), stringResource(R.string.share_vin_help), vin, { vin = it })
            Rule()
            SwitchRow(stringResource(R.string.share_details_switch), stringResource(R.string.share_details_help), details, { details = it })
            Rule()
            SwitchRow(stringResource(R.string.share_codes_switch), stringResource(R.string.share_codes_help), codes, { codes = it })
        }
        Block(head = stringResource(R.string.share_buyer_sees)) { SharedPagePreview(page) }
    }
}

@PreviewLightDark
@Composable
private fun ShareLogbookPreview() {
    OttoTheme {
        ShareLogbookScreen(
            car = SavedCar(CarId("Daily driver"), "Daily driver", null, emptyList()),
            units = Units.UsCustomary,
            onMakePdf = { PdfOutcome.Shared },
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
