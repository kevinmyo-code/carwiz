package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.obd.BmwCode

data class BmwBulletin(val number: String, val nhtsaId: Int, val cars: List<CarMatch>, val codes: Set<BmwCode>, val finding: String) {
    val source: Bulletin = Bulletin("BMW", number, nhtsaId)

    fun covers(car: CarDetails): Boolean = cars.any { it.fits(car) }
}

data class BmwCodeMeaning(val text: String, val namedIn: List<BmwBulletin>, val coversCar: Boolean) {
    init {
        require(namedIn.isNotEmpty()) { "a BMW code meaning comes from at least one bulletin: $text" }
    }

    val bulletinNumbers: String get() = namedIn.joinToString { it.number }
}

private val OTHER_FAULT_ON_OTHER_ENGINES = bmwCodes("2D55", "2D60", "2D61", "191C02")

object BmwCodeMeanings {
    val bulletins: List<BmwBulletin> = BMW_SIX_BULLETINS + BMW_B_SERIES_BULLETINS

    fun of(code: BmwCode, car: CarDetails): BmwCodeMeaning? {
        val text = BMW_CODE_TEXTS[code] ?: return null
        val naming = bulletins.filter { code in it.codes }
        val covering = naming.filter { it.covers(car) }
        if (covering.isEmpty() && code in OTHER_FAULT_ON_OTHER_ENGINES) return null
        return BmwCodeMeaning(text, covering.ifEmpty { naming }, coversCar = covering.isNotEmpty())
    }
}

internal fun bmwCodes(vararg codes: String): Set<BmwCode> = codes.map(::bmwCode).toSet()

internal fun bmwCode(code: String): BmwCode = checkNotNull(BmwCode.parse(code)) { "bad BMW code $code" }
