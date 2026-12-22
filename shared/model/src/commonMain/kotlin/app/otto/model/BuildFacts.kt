package app.otto.model

data class BuildFacts(val car: String?, val engine: Engine?, val build: Build) {
    val engineKind: String?
        get() {
            val burns = engine as? Engine.Combustion ?: return null
            return listOfNotNull(burns.induction?.let(inductionWords::getValue), burns.cylinders?.let(::cylinderWord)).joinToString(" ").takeIf(String::isNotEmpty)
        }

    private fun cylinderWord(cylinders: Int): String = when (build.engineForm) {
        EngineForm.V -> "V$cylinders"
        EngineForm.Flat -> "flat-$cylinders"
        null -> "$cylinders-cylinder"
    }

    private companion object {
        val inductionWords = mapOf(
            Induction.Turbocharged to "turbo",
            Induction.Supercharged to "supercharged",
            Induction.Twincharged to "twincharged",
        )
    }
}
