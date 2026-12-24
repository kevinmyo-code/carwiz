package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.cartools.CodeRepair
import app.otto.cartools.codeRepair
import app.otto.garage.ScanState
import app.otto.model.CarDetails
import app.otto.model.Units
import app.otto.obd.BmwCode
import app.otto.obd.DtcCode
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.BmwEngineCodes
import app.otto.voice.CarCode
import app.otto.voice.GuestOdometer
import app.otto.voice.GuestScan
import app.otto.voice.MonitorTally
import app.otto.voice.check.CarCheck
import app.otto.voice.check.CheckStep
import app.otto.voice.check.SinceClear
import app.otto.voice.check.VinNote
import app.otto.voice.check.foundCodes
import app.otto.voice.check.missesStoredCodes
import app.otto.voice.check.sinceClear
import app.otto.voice.check.vinNote
import kotlin.math.roundToInt

@Composable
fun CarSaysBlock(check: CarCheck.Known, scan: ScanState, units: Units, callLive: Boolean, actions: CarCheckActions) {
    val read = check.guest.scan
    if (read == null) {
        Block(head = stringResource(R.string.vin_from_car), spacing = OttoSpace.row) {
            Muted(stringResource(R.string.check_plug_in))
            ReadAsk(check.step, scan, callLive, stringResource(R.string.check_read), actions)
        }
        return
    }
    ListBlock(head = stringResource(R.string.vin_from_car)) {
        CodeRows(read, check.guest.details)
        read.prePurchase?.monitors?.let { FactRow(stringResource(R.string.check_self_checks), selfChecksText(it)) }
        read.sinceClear?.let { FactRow(stringResource(R.string.check_last_cleared), sinceClearText(it, units)) }
        FactRow(stringResource(R.string.check_mileage), mileageText(read.odometer, units))
        check.guest.vinNote?.let { FactRow(stringResource(R.string.detail_vin), stringResource(vinNoteText(it))) }
        Column(Modifier.padding(vertical = OttoSpace.row), verticalArrangement = Arrangement.spacedBy(OttoSpace.row)) {
            ReadAsk(check.step, scan, callLive, stringResource(R.string.check_read_again), actions)
        }
    }
}

@Composable
private fun ReadAsk(step: CheckStep, scan: ScanState, callLive: Boolean, readWord: String, actions: CarCheckActions) {
    when {
        callLive -> Muted(stringResource(R.string.check_on_call))
        step == CheckStep.Reading -> CheckProgress(step, scan, actions.read)
        step is CheckStep.LookingUp -> SecondButton(readWord, actions.read.onStart, Modifier.fillMaxWidth(), enabled = false)
        step is CheckStep.ReadStopped || step is CheckStep.ReadOwnCar || step is CheckStep.LastInOwnCar -> ReadNotice(step, actions)
        else -> SecondButton(readWord, actions.read.onStart, Modifier.fillMaxWidth())
    }
}

@Composable
private fun CodeRows(read: GuestScan, car: CarDetails) {
    val codes = read.foundCodes
    val count = when {
        codes == null -> stringResource(R.string.share_scan_not_read)
        codes.isEmpty() -> stringResource(R.string.check_no_codes)
        else -> codes.size.toString()
    }
    FactRow(stringResource(R.string.check_codes_now), count)
    codes?.forEach { code ->
        Rule()
        CodeLines(code.code, foundMeaning(code, car), OttoTheme.colors.ink) {
            if (code.pendingOnly) Chip(stringResource(R.string.code_kind_pending), ChipTone.Neutral)
        }
        codeRepair(code.code, car)?.let { CodeRepairLines(it) }
    }
    if (read.missesStoredCodes) FactRow(stringResource(R.string.check_stored_codes), stringResource(R.string.share_scan_not_read))
    if (read.bmwCodes is BmwEngineCodes.NotRead) FactRow(stringResource(R.string.bmw_codes), stringResource(R.string.share_scan_not_read))
}

@Composable
private fun CodeRepairLines(repair: CodeRepair) {
    var open by rememberSaveable(repair.fix) { mutableStateOf(false) }
    QuietButton(stringResource(if (open) R.string.check_repair_hide else R.string.check_repair), { open = !open }, Modifier.wordsAtStart())
    if (!open) return
    Column(Modifier.padding(bottom = OttoSpace.row), verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Text(stringResource(R.string.code_fix_cost, repair.costLowUsd, repair.costHighUsd), style = OttoTheme.type.strong, color = OttoTheme.colors.ink)
        Muted(stringResource(R.string.code_causes))
        repair.causes.forEachIndexed { at, cause -> NumberedRow(at + 1, cause.replaceFirstChar { it.titlecase() }, detail = null) }
        Muted(stringResource(R.string.code_fix))
        Text(repair.fix, style = OttoTheme.type.body, color = OttoTheme.colors.ink)
    }
}

@Composable
private fun foundMeaning(code: CarCode, car: CarDetails): String {
    val shared = DtcCode.parse(code.code)
    return if (shared != null) codeMeaning(shared, car.make) else BmwCode.parse(code.code)?.let { bmwCodeMeaning(it, car) } ?: code.meaning
}

@Composable
private fun selfChecksText(monitors: MonitorTally): String = when {
    monitors.supported == 0 -> stringResource(R.string.check_self_checks_none)
    monitors.incomplete == 0 -> stringResource(R.string.check_self_checks_done)
    else -> stringResource(R.string.check_self_checks_left, monitors.incomplete, monitors.supported)
}

@Composable
private fun sinceClearText(since: SinceClear, units: Units): String = when (since) {
    SinceClear.NotRead -> stringResource(R.string.share_scan_not_read)
    is SinceClear.Driven -> agoText(drivenText(since, units), since.atLeast)
    is SinceClear.WarmedUp -> agoText(pluralStringResource(R.plurals.check_drives, since.times, since.times), since.atLeast)
}

@Composable
private fun agoText(span: String, atLeast: Boolean): String = stringResource(if (atLeast) R.string.check_over_ago else R.string.check_ago, span)

@Composable
fun drivenText(since: SinceClear.Driven, units: Units): String = kilometresText(since.kilometres, units)

@Composable
private fun mileageText(odometer: GuestOdometer, units: Units): String = when (odometer) {
    is GuestOdometer.Kilometres -> kilometresText(odometer.value, units)
    GuestOdometer.NotReported -> stringResource(R.string.check_mileage_missing)
    is GuestOdometer.NotRead -> stringResource(R.string.share_scan_not_read)
}

@Composable
private fun kilometresText(kilometres: Double, units: Units): String =
    stringResource(R.string.odometer_reading, units.distance.fromKilometres(kilometres).roundToInt(), units.distance.symbol)

@StringRes
private fun vinNoteText(note: VinNote): Int = when (note) {
    VinNote.Matches -> R.string.check_vin_matches
    VinNote.Differs -> R.string.check_vin_differs
    VinNote.NotRead -> R.string.share_scan_not_read
}
