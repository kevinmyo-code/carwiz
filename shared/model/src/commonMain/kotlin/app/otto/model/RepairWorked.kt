package app.otto.model

enum class RepairWorked(val wire: String) {
    Yes("yes"),
    No("no"),
    NotSure("not_sure"),
    ;

    companion object {
        fun ofWire(wire: String): RepairWorked? = entries.firstOrNull { it.wire == wire }
    }
}
