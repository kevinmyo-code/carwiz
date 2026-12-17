package app.otto.cartools

import app.otto.garage.CallLive
import app.otto.garage.playbook.Playbooks
import app.otto.model.CarDetails
import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.voice.CodePlaybooks
import app.otto.voice.PlaybookLookup

class GarageCodePlaybooks(private val car: () -> CarDetails, private val live: () -> CallLive, private val units: Units) : CodePlaybooks {
    override fun lookUp(code: String): PlaybookLookup {
        val dtc = DtcCode.parse(code.filterNot { it.isWhitespace() || it == '-' }.uppercase()) ?: return PlaybookLookup.NotACode(code)
        val playbook = Playbooks.of(dtc) ?: return PlaybookLookup.NoPlaybook(dtc.value)
        return PlaybookLookup.Found(playbookFacts(dtc, playbook, car(), live(), units))
    }
}
