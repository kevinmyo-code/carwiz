package app.otto.garage.playbook

import app.otto.obd.DtcCode

data class CodePlaybook(
    val codes: Set<DtcCode>,
    val causes: List<String>,
    val test: LiveTest?,
    val fix: String,
    val cost: CostRange,
    val variants: List<PlaybookVariant> = emptyList(),
) {
    init {
        require(codes.isNotEmpty()) { "a playbook covers at least one code" }
        require(causes.isNotEmpty()) { "a playbook names at least one cause" }
    }
}

data class CostRange(val lowUsd: Int, val highUsd: Int) {
    init {
        require(lowUsd in 0..highUsd) { "a cost range runs from low to high: $lowUsd to $highUsd" }
    }
}

data class PlaybookVariant(val match: CarMatch, val causes: List<String>)

data class CarMatch(val make: String, val models: Set<String> = emptySet(), val years: IntRange? = null, val engine: String? = null)

internal fun codes(vararg text: String): Set<DtcCode> = text.map { checkNotNull(DtcCode.parse(it)) { "$it is not a trouble code" } }.toSet()
