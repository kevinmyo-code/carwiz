package app.otto.garage.playbook

import app.otto.obd.DtcCode

object Playbooks {
    val all: List<CodePlaybook> = FUEL_TRIM_PLAYBOOKS + CATALYST_PLAYBOOKS + MISFIRE_PLAYBOOKS + EVAP_PLAYBOOKS + THERMOSTAT_PLAYBOOKS + OXYGEN_SENSOR_PLAYBOOKS

    private val byCode: Map<DtcCode, CodePlaybook> = all.flatMap { playbook -> playbook.codes.map { it to playbook } }.toMap()

    fun of(code: DtcCode): CodePlaybook? = byCode[code]
}
