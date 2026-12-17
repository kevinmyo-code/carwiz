package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.obd.DtcCode

data class PlaybookVariant(val cars: List<CarMatch>, val codes: Set<DtcCode>, val finding: String, val source: Bulletin) {
    init {
        require(cars.isNotEmpty()) { "a variant names the cars its bulletin covers: ${source.said}" }
        require(codes.isNotEmpty()) { "a variant names the codes its bulletin covers: ${source.said}" }
        require(finding.isNotBlank()) { "a variant says what the bulletin found: ${source.said}" }
    }

    fun covers(code: DtcCode, car: CarDetails): Boolean = code in codes && cars.any { it.fits(car) }
}

data class Bulletin(val maker: String, val number: String?, val nhtsaId: Int) {
    val said: String get() = "${listOfNotNull(maker, number).joinToString(" ")}, NHTSA manufacturer communication $nhtsaId"
}
