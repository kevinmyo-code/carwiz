package app.otto.garage.playbook

import app.otto.model.RepairKind

data class Cause(val text: String, val kinds: List<RepairKind>) {
    constructor(text: String, vararg kinds: RepairKind) : this(text, kinds.toList())

    init {
        require(kinds.isNotEmpty()) { "a cause names at least one repair kind: $text" }
        require(RepairKind.Other !in kinds || kinds.size == 1) { "a cause with a known repair kind does not also say other: $text" }
    }
}
