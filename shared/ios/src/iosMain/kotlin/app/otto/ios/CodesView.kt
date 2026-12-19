package app.otto.ios

import app.otto.cartools.frameFor
import app.otto.garage.ActiveCode
import app.otto.garage.SavedCar
import app.otto.garage.activeCodes
import app.otto.model.Units
import app.otto.obd.CarScan
import app.otto.obd.CodeKind
import app.otto.obd.CodeMeaning
import app.otto.obd.CodeMeanings
import app.otto.obd.DtcCode
import app.otto.obd.Reading

class CodesView internal constructor(val rows: List<CodeRowView>, val noCodes: Boolean, val failures: List<CodesFailureView>)

class CodeRowView internal constructor(val code: String, val kinds: List<String>, val meaning: String?, val frame: FrameLookupView)

class CodesFailureView internal constructor(val kind: String, val noAnswer: Boolean)

internal fun codesView(car: SavedCar, units: Units): CodesView? = car.scans.lastOrNull()?.let { codesView(it.reads) { code -> frameLookupView(car.frameFor(code, units)) } }

private fun codesView(reads: CarScan, frame: (DtcCode) -> FrameLookupView): CodesView {
    val active = reads.activeCodes()
    val failures = listOf(CodeKind.Stored to reads.stored, CodeKind.Pending to reads.pending, CodeKind.Permanent to reads.permanent)
        .mapNotNull { (kind, reading) -> (reading as? Reading.NotRead)?.let { kind to it } }
    return CodesView(
        rows = active.map { codeRowView(it, frame(it.code)) },
        noCodes = active.isEmpty() && failures.none { it.first != CodeKind.Permanent },
        failures = failures.map { (kind, failure) -> CodesFailureView(kind.name, failure == Reading.NotRead.NoData) },
    )
}

private fun codeRowView(active: ActiveCode, frame: FrameLookupView): CodeRowView = CodeRowView(
    code = active.code.value,
    kinds = active.kinds.sortedBy { it.ordinal }.map { it.name },
    meaning = meaningOf(active.code),
    frame = frame,
)

internal fun meaningOf(code: DtcCode): String? = when (val known = CodeMeanings.of(code, null)) {
    is CodeMeaning.Known -> known.text
    is CodeMeaning.MakerKnown, is CodeMeaning.MakerSpecific, CodeMeaning.Unknown -> null
}
