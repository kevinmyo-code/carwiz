package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.Engine
import kotlin.math.roundToInt

internal object SavedDetailWords {
    val nameDetails = setOf(CriticalDetail.Year, CriticalDetail.Make, CriticalDetail.Model)

    fun items(save: CleanSave.Details): Map<CriticalDetail, String> = with(save.details) {
        listOfNotNull(
            make?.let { CriticalDetail.Make to it },
            model?.let { CriticalDetail.Model to it },
            year?.let { CriticalDetail.Year to it.toString() },
            engine?.let { CriticalDetail.Engine to engineWords(it) },
            fuel?.let { CriticalDetail.Fuel to CarSetupFacts.fuelWords.getValue(it) },
            save.odometer?.let { CriticalDetail.Odometer to it.spoken },
        ).toMap()
    }

    fun carName(details: CarDetails): String =
        listOfNotNull(details.year?.toString(), details.make, details.model).joinToString(" ").ifEmpty { "car" }

    fun listed(items: Map<CriticalDetail, String>): String =
        items.map { (detail, value) -> "${CarDetailsArguments.detailNames.getValue(detail)}, $value" }.let { parts ->
            if (parts.size == 1) parts.single() else parts.dropLast(1).joinToString(", ") + ", and " + parts.last()
        }

    fun skipped(details: Set<CriticalDetail>): String = details.sorted().map { CarDetailsArguments.detailNames.getValue(it) }.let { names ->
        if (names.size == 1) names.single() else names.dropLast(1).joinToString(", ") + " and " + names.last()
    }

    private fun engineWords(engine: Engine): String = when (engine) {
        Engine.ElectricMotor -> "electric motor"
        is Engine.Combustion -> listOfNotNull(
            "${(engine.liters * 10).roundToInt() / 10.0} litre" + engine.cylinders?.let { " $it-cylinder" }.orEmpty(),
            engine.induction?.let(ExactCarFacts.inductionWords::getValue),
            engine.family,
        ).joinToString(" ")
    }
}
