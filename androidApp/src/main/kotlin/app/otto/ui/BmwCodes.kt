package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.garage.playbook.BmwCodeMeaning
import app.otto.garage.playbook.BmwCodeMeanings
import app.otto.model.CarDetails
import app.otto.obd.BmwCode
import app.otto.obd.BmwFaults
import app.otto.obd.Reading
import app.otto.theme.OttoTheme

@Composable
fun BmwCodesSection(read: Reading<BmwFaults>, car: CarDetails, modifier: Modifier = Modifier) {
    ListBlock(modifier, head = stringResource(R.string.bmw_codes)) {
        when (read) {
            is Reading.NotRead -> BlockLine(stringResource(R.string.bmw_codes_failed))
            is Reading.Read -> when (val faults = read.value) {
                is BmwFaults.Read -> BmwFaultRows(faults, car)
                BmwFaults.AdapterCannotAddress -> BlockLine(stringResource(R.string.bmw_codes_cannot_address))
                BmwFaults.DmeSilent -> BlockLine(stringResource(R.string.bmw_codes_dme_silent))
                BmwFaults.DmeRefused -> BlockLine(stringResource(R.string.bmw_codes_dme_refused))
            }
        }
    }
}

@Composable
private fun BmwFaultRows(read: BmwFaults.Read, car: CarDetails) {
    if (read.faults.isEmpty()) {
        BlockLine(stringResource(R.string.no_bmw_codes))
        return
    }
    Ruled(read.faults) { fault ->
        CodeLines(fault.code.value, bmwCodeMeaning(fault.code, car), OttoTheme.colors.ink) {
            if (read.failingNow(fault)) Chip(stringResource(R.string.bmw_failing_now), ChipTone.Alert)
        }
    }
}

@Composable
fun bmwListedMeaning(meaning: BmwCodeMeaning): String = stringResource(R.string.bmw_code_listed, meaning.text.replaceFirstChar(Char::uppercaseChar), meaning.bulletinNumbers)

@Composable
internal fun bmwCodeMeaning(code: BmwCode, car: CarDetails): String = BmwCodeMeanings.of(code, car)
    ?.let { bmwListedMeaning(it) }
    ?: stringResource(R.string.bmw_code_unlisted)
