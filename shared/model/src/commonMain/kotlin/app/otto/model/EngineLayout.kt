package app.otto.model

enum class EngineLayout(val cylinders: Int, val banks: Int) {
    Inline4(cylinders = 4, banks = 1),
    Inline6(cylinders = 6, banks = 1),
    V6(cylinders = 6, banks = 2),
    V8(cylinders = 8, banks = 2),
    ;

    val rows: Int get() = cylinders / banks
}

enum class EngineMount { Lengthwise, Crosswise }

enum class IgnitionCoils { OnePerCylinder, Shared }

data class EnginePlan(
    val layout: EngineLayout,
    val mount: EngineMount,
    val turbo: Boolean = false,
    val coils: IgnitionCoils = IgnitionCoils.OnePerCylinder,
    val crossflow: Boolean = true,
)
