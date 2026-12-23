package app.otto.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.cartools.RecallsShown
import app.otto.garage.SavedCar
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.theme.OttoTheme
import app.otto.voice.KnowledgePack
import app.otto.voice.VehicleKey

private const val VIN_CHECK = "https://www.nhtsa.gov/recalls"

@Composable
fun RecallsScreen(car: SavedCar, shown: RecallsShown, onTryAgain: () -> Unit, onEditDetails: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    CheckPageBody(stringResource(R.string.recalls), VehicleKey.of(car.details)?.spoken ?: car.name, onBack, modifier) {
        when (shown) {
            RecallsShown.Loading -> item { WaitingBlock(stringResource(R.string.recalls_loading)) }
            is RecallsShown.DetailsNeeded -> item {
                NoRecordsBlock(stringResource(R.string.recalls_need_details, namesOf(shown.missing)), stringResource(R.string.edit_details), onEditDetails)
            }
            is RecallsShown.NotMatched -> item { NoRecordsBlock(stringResource(R.string.recalls_not_matched, shown.vehicle.spoken)) }
            is RecallsShown.Unavailable -> item { NoRecordsBlock(stringResource(R.string.recalls_unavailable), stringResource(R.string.try_again), onTryAgain) }
            is RecallsShown.Shown -> {
                item { RecallCountBlock(shown.pack) }
                items(shown.pack.recalls, key = { it.campaignNumber }) { RecallBlock(it, namesModels = shown.pack.filedUnder.size > 1) }
                item { ComplaintsBlock(shown.pack.ownerReports) }
                item { Note(stringResource(R.string.recalls_source, dayText(shown.pack.readAt))) }
            }
        }
    }
}

@Composable
private fun RecallCountBlock(pack: KnowledgePack) {
    val links = LocalUriHandler.current
    val none = pack.recalls.isEmpty()
    Block {
        Text(
            if (none) stringResource(R.string.recalls_none) else pluralStringResource(R.plurals.recalls_count, pack.recalls.size, pack.recalls.size),
            style = OttoTheme.type.state,
            color = OttoTheme.colors.ink,
        )
        Text(stringResource(if (none) R.string.recalls_none_line else R.string.recalls_not_every_car), style = OttoTheme.type.body, color = OttoTheme.colors.ink)
        if (pack.stale) Muted(stringResource(R.string.recalls_stale, dayText(pack.readAt)))
        SecondButton(stringResource(R.string.recalls_check_vin), { links.openUri(VIN_CHECK) }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun NoRecordsBlock(text: String, button: String? = null, onClick: () -> Unit = {}) {
    Block {
        Text(text, style = OttoTheme.type.body, color = OttoTheme.colors.ink)
        button?.let { SecondButton(it, onClick, Modifier.fillMaxWidth()) }
    }
}

@Composable
private fun namesOf(details: List<CriticalDetail>): String = listed(details.map { stringResource(gapWord(CriticalGap.Missing(it))) })
