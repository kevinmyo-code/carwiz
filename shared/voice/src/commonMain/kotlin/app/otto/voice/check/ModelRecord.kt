package app.otto.voice.check

import app.otto.voice.KnowledgeLookup
import app.otto.voice.KnowledgePack
import app.otto.voice.VehicleKey
import app.otto.voice.plainComponent

sealed interface ModelRecord {
    val vehicle: VehicleKey?

    data object CarUnknown : ModelRecord {
        override val vehicle: VehicleKey? = null
    }

    data class Looking(override val vehicle: VehicleKey) : ModelRecord

    data class Found(override val vehicle: VehicleKey, val recalls: Int, val complaints: List<ComplaintCount>) : ModelRecord

    data class NotListed(override val vehicle: VehicleKey) : ModelRecord

    data class Failed(override val vehicle: VehicleKey) : ModelRecord
}

data class ComplaintCount(val part: String, val complaints: Int)

internal fun ModelRecord.about(vehicle: VehicleKey?): ModelRecord = when (vehicle) {
    null -> ModelRecord.CarUnknown
    this.vehicle -> this
    else -> ModelRecord.Looking(vehicle)
}

internal fun modelRecord(vehicle: VehicleKey, lookup: KnowledgeLookup?): ModelRecord = when (lookup) {
    is KnowledgeLookup.Found -> ModelRecord.Found(vehicle, lookup.pack.recalls.size, mostReported(lookup.pack))
    KnowledgeLookup.NotMatched -> ModelRecord.NotListed(vehicle)
    KnowledgeLookup.Loading, is KnowledgeLookup.Unavailable, null -> ModelRecord.Failed(vehicle)
}

private const val MOST_REPORTED = 2
private const val NO_PART = "unknown or other"
private val shortened = Regex("\\([a-z]+\\)")

private fun mostReported(pack: KnowledgePack): List<ComplaintCount> = pack.ownerReports.components
    .filter { it.complaints > 0 && plainComponent(it.component) != NO_PART }
    .sortedByDescending { it.complaints }
    .take(MOST_REPORTED)
    .map { ComplaintCount(partName(it.component), it.complaints) }

private fun partName(component: String): String =
    plainComponent(component).replace(shortened) { it.value.uppercase() }.replaceFirstChar(Char::uppercase)
