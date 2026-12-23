package app.otto.garage

import app.otto.model.BeforeService
import app.otto.model.Build
import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.DecodeWarning
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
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
    val engineCode: String? = null,
    val induction: String? = null,
    val engineName: String? = null,
    val electricMotor: Boolean = false,
    val fuel: String? = null,
    val build: BuildRecord? = null,
    val checkDigitWrong: Boolean = false,
    val warnings: List<String> = emptyList(),
    val problem: String? = null,
    val factoryAsked: Boolean = false,
) {
    fun decode(): VinDecode? = when (outcome) {
        DECODED -> decodedDetails()?.let { details -> decodeWarnings()?.let { VinDecode.Decoded(details, it, factoryAsked) } }
        UNKNOWN_VIN -> VinDecode.UnknownVin
        FAILED -> VinDecode.Failed(LookupProblem.entries.firstOrNull { it.name == problem } ?: LookupProblem.BadAnswer)
        else -> null
    }

    private fun decodedDetails(): CarDetails? {
        val induction = induction?.let { inductionNamed(it) ?: return null }
        val build = build?.let { it.build() ?: return null } ?: Build.None
        return CarDetails(make, model, year, engineOf(liters, cylinders, engineCode, induction, engineName, electricMotor), fuelNamed(fuel), build)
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
                val engine = EngineFields.of(engine)
                DecodeRecord(
                    outcome = DECODED,
                    make = make,
                    model = model,
                    year = year,
                    liters = engine.liters,
                    cylinders = engine.cylinders,
                    engineCode = engine.code,
                    induction = engine.induction,
                    engineName = engine.name,
                    electricMotor = engine.electricMotor,
                    fuel = fuel?.name,
                    build = BuildRecord.of(build),
                    warnings = decode.warnings.map { it.name }.sorted(),
                    factoryAsked = decode.factoryAsked,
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
    val engineCode: String? = null,
    val induction: String? = null,
    val engineName: String? = null,
    val electricMotor: Boolean = false,
    val fuel: String? = null,
    val build: BuildRecord? = null,
) {
    fun details(): CarDetails? {
        val known = fuel?.let { fuelNamed(it) ?: return null }
        val induction = induction?.let { inductionNamed(it) ?: return null }
        val build = build?.let { it.build() ?: return null } ?: Build.None
        return CarDetails(make, model, year, engineOf(liters, cylinders, engineCode, induction, engineName, electricMotor), known, build)
    }

    companion object {
        fun of(details: CarDetails) = with(details) {
            val engine = EngineFields.of(engine)
            ToldRecord(make, model, year, engine.liters, engine.cylinders, engine.code, engine.induction, engine.name, engine.electricMotor, fuel?.name, BuildRecord.of(build))
        }
    }
}

private data class EngineFields(
    val liters: Double?,
    val cylinders: Int?,
    val code: String?,
    val induction: String?,
    val name: String?,
    val electricMotor: Boolean,
) {
    companion object {
        fun of(engine: Engine?): EngineFields {
            val combustion = engine as? Engine.Combustion
            return EngineFields(
                combustion?.liters,
                combustion?.cylinders,
                combustion?.code,
                combustion?.induction?.name,
                combustion?.name,
                engine == Engine.ElectricMotor,
            )
        }
    }
}

private fun engineOf(liters: Double?, cylinders: Int?, code: String?, induction: Induction?, name: String?, electricMotor: Boolean): Engine? = when {
    electricMotor -> Engine.ElectricMotor
    liters != null -> Engine.Combustion(liters, cylinders, code, induction, name)
    else -> null
}

private fun fuelNamed(name: String?): Fuel? = Fuel.entries.firstOrNull { it.name == name }

private fun inductionNamed(name: String): Induction? = Induction.entries.firstOrNull { it.name == name }

@Serializable
internal data class OdometerRecord(val miles: Int, val at: Long) {
    fun reading(source: OdometerSource) = OdometerReading(Miles(miles), Instant.fromEpochMilliseconds(at), source)

    companion object {
        fun of(reading: OdometerReading) = OdometerRecord(reading.miles.value, reading.at.toEpochMilliseconds())
    }
}

@Serializable
internal data class ToldOdometerRecord(val miles: Int, val at: Long, val beforeService: BeforeServiceRecord? = null) {
    fun reading() = OdometerRecord(miles, at).reading(OdometerSource.Told)

    fun beforeService() = beforeService?.let { BeforeService(it.told?.reading(OdometerSource.Told)) }

    companion object {
        fun of(reading: OdometerReading, before: BeforeService?) =
            OdometerRecord.of(reading).let { ToldOdometerRecord(it.miles, it.at, before?.let { known -> BeforeServiceRecord(known.told?.let(OdometerRecord::of)) }) }
    }
}

@Serializable
internal data class BeforeServiceRecord(val told: OdometerRecord? = null)

internal object NotKnownRecord {
    val serializer: KSerializer<Map<String, Long>> = MapSerializer(String.serializer(), Long.serializer())

    fun notKnown(record: Map<String, Long>): Map<CriticalDetail, Instant>? = record.entries.associate { (name, at) ->
        (CriticalDetail.entries.firstOrNull { it.name == name } ?: return null) to Instant.fromEpochMilliseconds(at)
    }

    fun of(notKnown: Map<CriticalDetail, Instant>): Map<String, Long> =
        notKnown.entries.associate { (detail, at) -> detail.name to at.toEpochMilliseconds() }
}
