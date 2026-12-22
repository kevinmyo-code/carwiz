package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.cartools.sheet
import app.otto.garage.ActiveCode
import app.otto.garage.CodesNotRead
import app.otto.garage.OttosGuess
import app.otto.garage.SavedCar
import app.otto.garage.SharedFrame
import app.otto.garage.SharedScan
import app.otto.garage.noCodes
import app.otto.garage.playbook.BmwCodeMeanings
import app.otto.model.CarDetails
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.Units
import app.otto.obd.BmwFaults
import app.otto.obd.MonitorState
import app.otto.obd.Reading
import app.otto.obd.Readiness
import app.otto.voice.readFigure

sealed interface PrintedScanRow {
    data class Code(val code: String, val meaning: String, val tag: String?) : PrintedScanRow

    data class Reading(val name: String, val value: String) : PrintedScanRow

    data class Line(val text: String) : PrintedScanRow
}

data class PrintedSection(val head: String, val note: String?, val rows: List<PrintedScanRow>)

data class PrintedScan(val label: String, val model: String, val facts: List<String>, val source: String, val sections: List<PrintedSection>)

@Composable
fun printedScan(car: SavedCar, shared: SharedScan, units: Units) = PrintedScan(
    label = stringResource(R.string.share_scan_page_label),
    model = carModel(car),
    facts = listOfNotNull(
        car.details.engine?.let { engineText(it) },
        shared.vin?.let { stringResource(R.string.share_vin, it.value) } ?: stringResource(R.string.share_vin_hidden),
        shared.odometer?.let { mileageLine(it, units) },
        stringResource(R.string.share_scan_scanned, dayAndTimeText(shared.at)),
    ),
    source = stringResource(R.string.share_scan_source),
    sections = listOfNotNull(
        codesSection(shared, car.details.make),
        shared.bmwEngine?.let { bmwSection(it, car.details) },
        frameSection(shared.frame, car.details, units),
        monitorsSection(shared.readiness),
        guessSection(shared.guesses),
    ),
)

@Composable
private fun mileageLine(reading: OdometerReading, units: Units): String = stringResource(
    when (reading.source) {
        OdometerSource.Car -> R.string.share_scan_miles_car
        OdometerSource.Told -> R.string.share_scan_miles_told
        OdometerSource.Estimated -> R.string.share_scan_miles_estimated
    },
    distanceText(reading.miles, units),
    dayText(reading.at),
)

@Composable
private fun codesSection(shared: SharedScan, make: String?) = PrintedSection(
    head = stringResource(R.string.codes),
    note = null,
    rows = listOf(engineLight(shared.readiness)) +
        shared.codes.map { codeRow(it, make) } +
        listOfNotNull(stringResource(R.string.no_codes).takeIf { noCodes(shared.codes, shared.codesNotRead) }?.let(PrintedScanRow::Line)) +
        shared.codesNotRead.map { PrintedScanRow.Line(notReadLine(it)) } +
        listOfNotNull(shared.lastClear?.let { PrintedScanRow.Line(stringResource(R.string.share_scan_last_clear, dayAndTimeText(it.at))) }),
)

@Composable
private fun engineLight(readiness: Readiness?) = PrintedScanRow.Reading(
    stringResource(R.string.share_scan_light),
    stringResource(
        when (readiness?.checkEngineLightOn) {
            true -> R.string.share_scan_light_on
            false -> R.string.share_scan_light_off
            null -> R.string.share_scan_not_read
        },
    ),
)

@Composable
private fun codeRow(active: ActiveCode, make: String?) = PrintedScanRow.Code(
    code = active.code.value,
    meaning = listedMeaning(active.code, make) ?: stringResource(R.string.share_scan_maker_code),
    tag = active.kinds.sortedBy { it.ordinal }.map { stringResource(kindTag(it)) }.joinToString(),
)

@Composable
private fun notReadLine(missed: CodesNotRead): String = stringResource(
    if (missed.why == Reading.NotRead.NoData) R.string.share_scan_codes_no_answer else R.string.share_scan_codes_not_read,
    stringResource(kindWord(missed.kind)),
)

@Composable
private fun bmwSection(read: Reading<BmwFaults>, car: CarDetails) = PrintedSection(
    head = stringResource(R.string.bmw_codes),
    note = null,
    rows = when (read) {
        is Reading.NotRead -> listOf(PrintedScanRow.Line(stringResource(R.string.share_scan_bmw_not_read)))
        is Reading.Read -> when (val faults = read.value) {
            is BmwFaults.Read -> bmwRows(faults, car)
            BmwFaults.AdapterCannotAddress -> listOf(PrintedScanRow.Line(stringResource(R.string.bmw_codes_cannot_address)))
            BmwFaults.DmeSilent -> listOf(PrintedScanRow.Line(stringResource(R.string.bmw_codes_dme_silent)))
            BmwFaults.DmeRefused -> listOf(PrintedScanRow.Line(stringResource(R.string.bmw_codes_dme_refused)))
        }
    },
)

@Composable
private fun bmwRows(read: BmwFaults.Read, car: CarDetails): List<PrintedScanRow> {
    if (read.faults.isEmpty()) return listOf(PrintedScanRow.Line(stringResource(R.string.no_bmw_codes)))
    return read.faults.map { fault ->
        PrintedScanRow.Code(
            code = fault.code.value,
            meaning = BmwCodeMeanings.of(fault.code, car)?.let { bmwListedMeaning(it) } ?: stringResource(R.string.share_scan_bmw_unlisted),
            tag = stringResource(R.string.bmw_failing_now).takeIf { read.failingNow(fault) },
        )
    }
}

@Composable
private fun frameSection(frame: SharedFrame, car: CarDetails, units: Units): PrintedSection = when (frame) {
    is SharedFrame.Stored -> {
        val code = frame.newest.frame.code.value
        PrintedSection(
            head = stringResource(R.string.share_scan_frame, code),
            note = stringResource(R.string.share_scan_frame_read, code, dayAndTimeText(frame.newest.readAt)),
            rows = frame.newest.sheet(car, units).rows.map { (value, _) ->
                PrintedScanRow.Reading(value.name.replaceFirstChar { it.titlecase() }, value.readFigure?.let { "$it ${value.unit}".trim() } ?: stringResource(R.string.share_scan_not_read))
            },
        )
    }
    SharedFrame.NoneStored -> PrintedSection(stringResource(R.string.freeze_frame_title), null, listOf(PrintedScanRow.Line(stringResource(R.string.share_scan_no_frame))))
    SharedFrame.NotRead -> PrintedSection(stringResource(R.string.freeze_frame_title), null, listOf(PrintedScanRow.Line(stringResource(R.string.share_scan_frame_not_read))))
}

@Composable
private fun monitorsSection(readiness: Readiness?) = PrintedSection(
    head = stringResource(R.string.share_scan_monitors),
    note = null,
    rows = when {
        readiness == null -> listOf(PrintedScanRow.Line(stringResource(R.string.share_scan_monitors_not_read)))
        readiness.monitors.isEmpty() -> listOf(PrintedScanRow.Line(stringResource(R.string.share_scan_no_monitors)))
        else -> readiness.monitors.entries.sortedBy { it.key.ordinal }.map { (monitor, state) ->
            PrintedScanRow.Reading(stringResource(monitorName(monitor)), stringResource(if (state == MonitorState.Complete) R.string.monitor_complete else R.string.monitor_incomplete))
        }
    },
)

@Composable
private fun guessSection(guesses: List<OttosGuess>): PrintedSection? {
    if (guesses.isEmpty()) return null
    return PrintedSection(
        head = stringResource(R.string.share_scan_guess_head),
        note = stringResource(R.string.share_scan_guess_note),
        rows = guesses.map { guess ->
            PrintedScanRow.Code(
                code = guess.codes.joinToString { it.value },
                meaning = stringResource(R.string.share_scan_guess_order, guess.kinds.joinToString { it.said }),
                tag = dayText(guess.call),
            )
        },
    )
}
