package app.otto.cartools

import app.otto.garage.playbook.BmwCodeMeaning
import app.otto.garage.playbook.BmwCodeMeanings
import app.otto.model.CarDetails
import app.otto.obd.BmwFault
import app.otto.obd.BmwFaults
import app.otto.obd.CarScan
import app.otto.obd.Reading
import app.otto.voice.BmwEngineCodes
import app.otto.voice.CarCode
import app.otto.voice.MeaningSource

private const val CANNOT_ADDRESS = "the adapter cannot use BMW's extended addressing, so it cannot reach the engine computer"
private const val DME_SILENT =
    "the engine computer did not answer on BMW's diagnostic CAN bus; BMWs built before about March 2007 need a BMW cable for this"
private const val DME_REFUSED = "the engine computer answered but refused both ways of asking for its fault memory"
private const val NOT_LISTED = "BMW engine computer code, not in the app's list"

internal fun CarScan.bmwCodesForOtto(car: CarDetails): BmwEngineCodes? = when (val read = bmwEngine) {
    null -> null
    is Reading.NotRead -> BmwEngineCodes.NotRead(reason(read))
    is Reading.Read -> when (val faults = read.value) {
        is BmwFaults.Read -> BmwEngineCodes.Read(faults.faults.map { bmwCode(it, faults.failingNow(it), car) })
        BmwFaults.AdapterCannotAddress -> BmwEngineCodes.NotRead(CANNOT_ADDRESS)
        BmwFaults.DmeSilent -> BmwEngineCodes.NotRead(DME_SILENT)
        BmwFaults.DmeRefused -> BmwEngineCodes.NotRead(DME_REFUSED)
    }
}

private fun bmwCode(fault: BmwFault, failing: Boolean, car: CarDetails): CarCode {
    val failingNow = if (failing) "; failing at the time of the scan" else ""
    val meaning = BmwCodeMeanings.of(fault.code, car)
        ?: return CarCode(fault.code.value, NOT_LISTED + failingNow, source = MeaningSource.MakerUnknown)
    return CarCode(fault.code.value, "${meaning.text}$failingNow; ${meaning.whereItIsNamed()}", source = MeaningSource.MakerBulletin)
}

private fun BmwCodeMeaning.whereItIsNamed(): String =
    if (coversCar) {
        namedIn.joinToString("; ") { "named in a BMW bulletin, ${it.source.said}, which found that ${it.finding}" }
    } else {
        "named in BMW bulletin $bulletinNumbers, but nothing shows that it covers this car, so do not tell the user what that bulletin found"
    }
