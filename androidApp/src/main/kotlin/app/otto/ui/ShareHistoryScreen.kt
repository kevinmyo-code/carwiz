package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import app.otto.garage.HistoryShare
import app.otto.garage.SavedCar
import app.otto.garage.sharedHistory
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlin.time.Clock
import kotlinx.datetime.TimeZone

@Composable
fun ShareHistoryScreen(
    car: SavedCar,
    units: Units,
    sharing: HistorySharing,
    onGive: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shows = HistoryShare()
    var vin by rememberSaveable { mutableStateOf(shows.vin) }
    var health by rememberSaveable { mutableStateOf(shows.health) }
    var details by rememberSaveable { mutableStateOf(shows.details) }
    val now = remember(car) { Clock.System.now() }
    val shared = remember(car, vin, health, details) { car.sharedHistory(HistoryShare(vin, health, details), now, TimeZone.currentSystemDefault()) }
    val page = printedHistory(car, shared, units, now)
    val spreadsheet = historySpreadsheet(shared, units)
    SharePdfScreen(
        title = stringResource(R.string.share_history),
        carName = car.name,
        intro = stringResource(R.string.share_intro),
        makes = if (shared.isEmpty) null else ({ sharing.pdf(page) }),
        onBack = onBack,
        modifier = modifier,
        makesSpreadsheet = if (shared.rows.isEmpty()) null else ({ sharing.spreadsheet(spreadsheet) }),
    ) {
        ListBlock(head = stringResource(R.string.share_show)) {
            SwitchRow(stringResource(R.string.share_vin_switch), stringResource(R.string.share_vin_help), vin, { vin = it })
            Rule()
            SwitchRow(stringResource(R.string.share_health_switch), stringResource(R.string.share_health_help), health, { health = it })
            Rule()
            SwitchRow(stringResource(R.string.share_details_switch), stringResource(R.string.share_details_help), details, { details = it })
        }
        Block(head = stringResource(R.string.share_buyer_sees)) { SharedPagePreview(page) }
        Muted(stringResource(R.string.share_only_pdf_sealed), Modifier.padding(horizontal = OttoSpace.row))
        ListBlock { OpenRow(stringResource(R.string.give_car), stringResource(R.string.give_car_line), onGive) }
    }
}

@PreviewLightDark
@Composable
private fun ShareHistoryPreview() {
    OttoTheme {
        ShareHistoryScreen(
            car = SavedCar(CarId("Daily driver"), "Daily driver", null, emptyList()),
            units = Units.UsCustomary,
            sharing = HistorySharing({ PdfOutcome.Shared }, { PdfOutcome.Shared }),
            onGive = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}
