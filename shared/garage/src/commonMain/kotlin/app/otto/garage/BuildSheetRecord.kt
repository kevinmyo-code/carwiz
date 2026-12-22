package app.otto.garage

import app.otto.model.FactoryOption
import app.otto.model.Vin
import kotlin.time.Instant
import kotlinx.serialization.Serializable

@Serializable
internal data class BuildSheetRecord(val givenAt: Long, val vin: String? = null, val options: List<FactoryOptionRecord>) {
    fun sheet(): BuildSheet? {
        val vin = vin?.let { Vin.parse(it) ?: return null }
        val options = options.map { FactoryOption.of(it.code, it.name) ?: return null }
        return if (options.size in BuildSheet.SIZES) BuildSheet(options, Instant.fromEpochMilliseconds(givenAt), vin) else null
    }

    companion object {
        fun of(sheet: BuildSheet) =
            BuildSheetRecord(sheet.givenAt.toEpochMilliseconds(), sheet.vin?.value, sheet.options.map { FactoryOptionRecord(it.code, it.name) })
    }
}

@Serializable
internal data class FactoryOptionRecord(val code: String? = null, val name: String)
