package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.garage.LogbookShare
import app.otto.garage.SavedCar
import app.otto.garage.sharedLogbook
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.FAILURE_SHOWN_FOR
import kotlinx.coroutines.launch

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
    var failure by remember { mutableStateOf<Any?>(null) }
    val scope = rememberCoroutineScope()
    val shared = remember(car, vin, details, codes) { car.sharedLogbook(LogbookShare(vin, details, codes)) }
    val page = printedLogbook(car, shared, units)
    Box(modifier) {
        Column(Modifier.fillMaxSize()) {
            TopBar(onBack)
            ScreenTitle(stringResource(R.string.share_logbook), line = car.name)
            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(start = OttoSpace.row, end = OttoSpace.row, bottom = OttoSpace.section),
                verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
            ) {
                Muted(stringResource(R.string.share_intro), Modifier.padding(horizontal = OttoSpace.row))
                ListBlock(head = stringResource(R.string.share_show)) {
                    SwitchRow(stringResource(R.string.share_vin_switch), stringResource(R.string.share_vin_help), vin, { vin = it })
                    Rule()
                    SwitchRow(stringResource(R.string.share_details_switch), stringResource(R.string.share_details_help), details, { details = it })
                    Rule()
                    SwitchRow(stringResource(R.string.share_codes_switch), stringResource(R.string.share_codes_help), codes, { codes = it })
                }
                Block(head = stringResource(R.string.share_buyer_sees)) { SharedPagePreview(page) }
            }
            Foot {
                CompositionLocalProvider(LocalButtonHeight provides OttoSize.footButton) {
                    MainButton(
                        stringResource(R.string.share_make_pdf),
                        {
                            scope.launch {
                                if (onMakePdf(page) == PdfOutcome.Failed) failure = Any()
                            }
                        },
                        Modifier.fillMaxWidth(),
                        enabled = shared.rows.isNotEmpty(),
                    )
                }
            }
        }
        failure?.let { Toast(stringResource(R.string.share_pdf_failed), key = it, shownFor = FAILURE_SHOWN_FOR, onGone = { failure = null }, Modifier.align(Alignment.BottomCenter)) }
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
