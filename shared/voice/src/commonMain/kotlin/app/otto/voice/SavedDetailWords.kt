package app.otto.voice

import app.otto.model.CriticalDetail
import app.otto.model.Engine
import kotlin.math.roundToInt

internal object SavedDetailWords {
    fun besidesTheName(save: CleanSave.Details): List<String> =
        listOfNotNull(save.details.engine?.let(::engineWords), save.details.fuel?.let(CarSetupFacts.fuelWords::getValue), save.odometer?.spoken)

    fun skipped(details: Set<CriticalDetail>): String = details.sorted().map { CarDetailsArguments.detailNames.getValue(it) }.let { names ->
        if (names.size == 1) names.single() else names.dropLast(1).joinToString(", ") + " and " + names.last()
    }

    private fun engineWords(engine: Engine): String = when (engine) {
        Engine.ElectricMotor -> "electric motor"
        is Engine.Combustion -> listOfNotNull(
            "${size(engine.liters)} liter" + engine.cylinders?.let { " $it-cylinder" }.orEmpty(),
            engine.name ?: engine.induction?.let(ExactCarFacts.inductionWords::getValue),
        ).joinToString(" ")
    }

    private fun size(liters: Double): String = ((liters * 10).roundToInt() / 10.0).toString().removeSuffix(".0")
}
