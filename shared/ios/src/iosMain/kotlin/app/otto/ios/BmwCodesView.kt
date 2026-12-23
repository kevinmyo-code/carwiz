package app.otto.ios

import app.otto.garage.playbook.BmwCodeMeanings
import app.otto.model.CarDetails
import app.otto.obd.BmwCode
import app.otto.obd.BmwFaults
import app.otto.obd.Reading

sealed class BmwCodesView

class BmwCodesReadView internal constructor(val rows: List<BmwCodeRowView>) : BmwCodesView()

class BmwCodesNotReadView internal constructor(val problem: String) : BmwCodesView()

class BmwCodeRowView internal constructor(val code: String, val failingNow: Boolean, val meaning: BmwMeaningView)

sealed class BmwMeaningView

class BmwListedMeaningView internal constructor(val text: String, val bulletin: String) : BmwMeaningView()

object BmwUnlistedMeaningView : BmwMeaningView()

internal fun bmwCodesView(read: Reading<BmwFaults>, car: CarDetails): BmwCodesView = when (read) {
    is Reading.NotRead -> BmwCodesNotReadView("NotRead")
    is Reading.Read -> when (val faults = read.value) {
        is BmwFaults.Read -> BmwCodesReadView(faults.faults.map { BmwCodeRowView(it.code.value, faults.failingNow(it), bmwMeaningView(it.code, car)) })
        BmwFaults.AdapterCannotAddress -> BmwCodesNotReadView("AdapterCannotAddress")
        BmwFaults.DmeSilent -> BmwCodesNotReadView("DmeSilent")
        BmwFaults.DmeRefused -> BmwCodesNotReadView("DmeRefused")
    }
}

internal fun bmwMeaningView(code: BmwCode, car: CarDetails): BmwMeaningView =
    BmwCodeMeanings.of(code, car)?.let { BmwListedMeaningView(it.text, it.bulletinNumbers) } ?: BmwUnlistedMeaningView
