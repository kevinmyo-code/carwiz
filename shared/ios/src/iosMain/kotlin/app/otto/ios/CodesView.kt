package app.otto.ios

import app.otto.cartools.frameFor
import app.otto.garage.ActiveCode
import app.otto.garage.SavedCar
import app.otto.garage.activeCodes
import app.otto.model.CarDetails
import app.otto.model.Units
import app.otto.obd.CarScan
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.obd.Reading

class CodesView internal constructor(val rows: List<CodeRowView>, val noCodes: Boolean, val failures: List<CodesFailureView>, val bmw: BmwCodesView?)

class CodeRowView internal constructor(val code: String, val kinds: List<String>, val meaning: CodeMeaningView, val frame: FrameLookupView)

class CodesFailureView internal constructor(val kind: String, val noAnswer: Boolean)

internal fun codesView(car: SavedCar, units: Units): CodesView? =
    car.scans.lastOrNull()?.let { codesView(it.reads, car.details) { code -> frameLookupView(car.frameFor(code, units)) } }

private fun codesView(reads: CarScan, car: CarDetails, frame: (DtcCode) -> FrameLookupView): CodesView {
    val active = reads.activeCodes()
    val failures = listOf(CodeKind.Stored to reads.stored, CodeKind.Pending to reads.pending, CodeKind.Permanent to reads.permanent)
        .mapNotNull { (kind, reading) -> (reading as? Reading.NotRead)?.let { kind to it } }
    return CodesView(
        rows = active.map { codeRowView(it, car.make, frame(it.code)) },
        noCodes = active.isEmpty() && failures.none { it.first != CodeKind.Permanent },
        failures = failures.map { (kind, failure) -> CodesFailureView(kind.name, failure == Reading.NotRead.NoData) },
        bmw = reads.bmwEngine?.let { bmwCodesView(it, car) },
    )
}

private fun codeRowView(active: ActiveCode, make: String?, frame: FrameLookupView): CodeRowView = CodeRowView(
    code = active.code.value,
    kinds = active.kinds.sortedBy { it.ordinal }.map { it.name },
    meaning = codeMeaningView(active.code, make),
    frame = frame,
)
