package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import kotlin.time.Instant
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer

@Serializable
internal data class DecodeRecord(
    val outcome: String,
    val make: String? = null,
    val model: String? = null,
    val year: Int? = null,
    val liters: Double? = null,
    val cylinders: Int? = null,
    val electricMotor: Boolean = false,
    val fuel: String? = null,
    val checkDigitWrong: Boolean = false,
    val warnings: List<String> = emptyList(),
    val problem: String? = null,
) {
    fun decode(): VinDecode? = when (outcome) {
        DECODED -> decodeWarnings()?.let { VinDecode.Decoded(CarDetails(make, model, year, engineOf(liters, cylinders, electricMotor), fuelNamed(fuel)), it) }
        UNKNOWN_VIN -> VinDecode.UnknownVin
        FAILED -> VinDecode.Failed(LookupProblem.entries.firstOrNull { it.name == problem } ?: LookupProblem.BadAnswer)
        else -> null
    }

    private fun decodeWarnings(): Set<DecodeWarning>? {
        val named = warnings.map { name -> DecodeWarning.entries.firstOrNull { it.name == name } ?: return null }
        return (named + listOfNotNull(DecodeWarning.CheckDigitWrong.takeIf { checkDigitWrong })).toSet()
    }

    companion object {
        private const val DECODED = "Decoded"
        private const val UNKNOWN_VIN = "UnknownVin"
        private const val FAILED = "Failed"

        fun of(decode: VinDecode): DecodeRecord = when (decode) {
            is VinDecode.Decoded -> with(decode.details) {
                val combustion = engine as? Engine.Combustion
                DecodeRecord(
                    outcome = DECODED,
                    make = make,
                    model = model,
                    year = year,
                    liters = combustion?.liters,
                    cylinders = combustion?.cylinders,
                    electricMotor = engine == Engine.ElectricMotor,
                    fuel = fuel?.name,
                    warnings = decode.warnings.map { it.name }.sorted(),
                )
            }
            VinDecode.UnknownVin -> DecodeRecord(UNKNOWN_VIN)
            is VinDecode.Failed -> DecodeRecord(FAILED, problem = decode.problem.name)
        }
    }
}

@Serializable
internal data class ToldRecord(
    val make: String? = null,
    val model: String? = null,
    val year: Int? = null,
    val liters: Double? = null,
    val cylinders: Int? = null,
    val electricMotor: Boolean = false,
    val fuel: String? = null,
) {
    fun details(): CarDetails? {
        val known = fuel?.let { fuelNamed(it) ?: return null }
        return CarDetails(make, model, year, engineOf(liters, cylinders, electricMotor), known)
    }

    companion object {
        fun of(details: CarDetails) = with(details) {
            val combustion = engine as? Engine.Combustion
            ToldRecord(make, model, year, combustion?.liters, combustion?.cylinders, engine == Engine.ElectricMotor, fuel?.name)
        }
    }
}

private fun engineOf(liters: Double?, cylinders: Int?, electricMotor: Boolean): Engine? = when {
    electricMotor -> Engine.ElectricMotor
    liters != null -> Engine.Combustion(liters, cylinders)
    else -> null
}

private fun fuelNamed(name: String?): Fuel? = Fuel.entries.firstOrNull { it.name == name }

@Serializable
internal data class OdometerRecord(val miles: Int, val at: Long) {
    fun reading(source: OdometerSource) = OdometerReading(Miles(miles), Instant.fromEpochMilliseconds(at), source)

    companion object {
        fun of(reading: OdometerReading) = OdometerRecord(reading.miles.value, reading.at.toEpochMilliseconds())
    }
}

internal object NotKnownRecord {
    val serializer: KSerializer<Map<String, Long>> = MapSerializer(String.serializer(), Long.serializer())

    fun notKnown(record: Map<String, Long>): Map<CriticalDetail, Instant>? = record.entries.associate { (name, at) ->
        (CriticalDetail.entries.firstOrNull { it.name == name } ?: return null) to Instant.fromEpochMilliseconds(at)
    }

    fun of(notKnown: Map<CriticalDetail, Instant>): Map<String, Long> =
        notKnown.entries.associate { (detail, at) -> detail.name to at.toEpochMilliseconds() }
}
