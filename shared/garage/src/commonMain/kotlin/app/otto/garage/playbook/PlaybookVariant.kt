package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.obd.DtcCode

data class PlaybookVariant(val cars: List<CarMatch>, val codes: Set<DtcCode>, val finding: String, val source: VariantSource) {
    init {
        require(cars.isNotEmpty()) { "a variant names the cars its bulletin covers: ${source.said}" }
        require(codes.isNotEmpty()) { "a variant names the codes its bulletin covers: ${source.said}" }
        require(finding.isNotBlank()) { "a variant says what the bulletin found: ${source.said}" }
    }

    fun covers(code: DtcCode, car: CarDetails): Boolean = code in codes && cars.any { it.fits(car) }
}

sealed interface VariantSource {
    val said: String
}

data class Bulletin(val maker: String, val number: String?, val nhtsaId: Int?) : VariantSource {
    init {
        require(number != null || nhtsaId != null) { "a $maker bulletin needs its number or its NHTSA id" }
    }

    override val said: String
        get() = listOfNotNull(listOfNotNull(maker, number).joinToString(" "), nhtsaId?.let { "NHTSA manufacturer communication $it" }).joinToString(", ")
}

data class FactoryManual(val book: String, val links: List<String>) : VariantSource {
    init {
        require(book.isNotBlank()) { "a factory manual source names its book: $links" }
        require(links.isNotEmpty() && links.all { it.startsWith("https://") }) { "the $book links to the pages that were read: $links" }
    }

    override val said: String get() = "the $book"
}

data class OwnerReports(val links: List<String>) : VariantSource {
    init {
        require(links.isNotEmpty() && links.all { it.startsWith("https://") }) { "owner reports link to the pages they come from: $links" }
    }

    override val said: String get() = "owner and mechanic reports, such as ${links.first()}"
}
