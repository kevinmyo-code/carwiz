package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.obd.DtcCode
import app.otto.obd.MakerFamily

object Playbooks {
    val all: List<CodePlaybook> = FUEL_TRIM_PLAYBOOKS + CATALYST_PLAYBOOKS + MISFIRE_PLAYBOOKS + EVAP_PLAYBOOKS + THERMOSTAT_PLAYBOOKS + OXYGEN_SENSOR_PLAYBOOKS +
        EGR_PLAYBOOKS + ENGINE_SENSOR_PLAYBOOKS + CAM_TIMING_PLAYBOOKS + POSITION_SENSOR_PLAYBOOKS + IDLE_PLAYBOOKS + KNOCK_SENSOR_PLAYBOOKS +
        TRANSMISSION_PLAYBOOKS

    val variants: List<PlaybookVariant> = BULLETIN_VARIANTS + OWNER_REPORTED_VARIANTS +
        BMW_VARIANTS +
        HONDA_BULLETIN_VARIANTS + MAZDA_BULLETIN_VARIANTS + SUZUKI_BULLETIN_VARIANTS +
        HONDA_OWNER_REPORTS + MAZDA_OWNER_REPORTS + SUZUKI_OWNER_REPORTS +
        MITSUBISHI_VARIANTS + NISSAN_VARIANTS + JEEP_VARIANTS + CHRYSLER_VARIANTS

    private val byCode: Map<DtcCode, CodePlaybook> = all.flatMap { playbook -> playbook.codes.map { it to playbook } }.toMap()

    val makers: Map<MakerFamily, List<CodePlaybook>> = mapOf(
        MakerFamily.Chrysler to CHRYSLER_PLAYBOOKS,
        MakerFamily.Bmw to BMW_PLAYBOOKS,
        MakerFamily.Honda to HONDA_PLAYBOOKS,
        MakerFamily.Mazda to MAZDA_PLAYBOOKS,
        MakerFamily.Mitsubishi to MITSUBISHI_PLAYBOOKS,
        MakerFamily.Nissan to NISSAN_PLAYBOOKS,
        MakerFamily.Suzuki to SUZUKI_PLAYBOOKS,
    )

    private val byMakerCode: Map<Pair<MakerFamily, DtcCode>, CodePlaybook> =
        makers.flatMap { (family, playbooks) -> playbooks.flatMap { playbook -> playbook.codes.map { (family to it) to playbook } } }.toMap()

    fun of(code: DtcCode): CodePlaybook? = byCode[code]

    fun forCar(code: DtcCode, make: String?): CodePlaybook? = of(code) ?: MakerFamily.of(make)?.let { byMakerCode[it to code] }

    fun variantsFor(code: DtcCode, car: CarDetails): List<PlaybookVariant> = variants.filter { it.covers(code, car) }
}
