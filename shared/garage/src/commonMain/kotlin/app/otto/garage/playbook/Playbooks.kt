package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.obd.DtcCode

object Playbooks {
    val all: List<CodePlaybook> = FUEL_TRIM_PLAYBOOKS + CATALYST_PLAYBOOKS + MISFIRE_PLAYBOOKS + EVAP_PLAYBOOKS + THERMOSTAT_PLAYBOOKS + OXYGEN_SENSOR_PLAYBOOKS +
        EGR_PLAYBOOKS + ENGINE_SENSOR_PLAYBOOKS + CAM_TIMING_PLAYBOOKS + POSITION_SENSOR_PLAYBOOKS + IDLE_PLAYBOOKS + KNOCK_SENSOR_PLAYBOOKS +
        TRANSMISSION_PLAYBOOKS

    val variants: List<PlaybookVariant> = BULLETIN_VARIANTS + OWNER_REPORTED_VARIANTS

    private val byCode: Map<DtcCode, CodePlaybook> = all.flatMap { playbook -> playbook.codes.map { it to playbook } }.toMap()

    fun of(code: DtcCode): CodePlaybook? = byCode[code]

    fun variantsFor(code: DtcCode, car: CarDetails): List<PlaybookVariant> = variants.filter { it.covers(code, car) }
}
