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
) {
    companion object {
        fun typical(layout: EngineLayout, turbo: Boolean = false): EnginePlan = EnginePlan(
            layout,
            when (layout) {
                EngineLayout.Inline4, EngineLayout.V6 -> EngineMount.Crosswise
                EngineLayout.Inline6, EngineLayout.V8 -> EngineMount.Lengthwise
            },
            turbo,
        )
    }
}

data class EngineDrawing(val plan: EnginePlan, val ofThisCar: Boolean)
