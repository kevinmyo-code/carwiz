package app.otto.garage

import app.otto.obd.ByteLink
import kotlinx.coroutines.flow.Flow

data class NearbyAdapter(val address: String, val name: String?) {
    val label: String get() = name ?: address
}

enum class RadioReadiness { Ready, Off, NotAllowed, LocationOff }

fun RadioReadiness.problem(): ScanProblem? = when (this) {
    RadioReadiness.Off -> ScanProblem.BluetoothOff
    RadioReadiness.NotAllowed -> ScanProblem.NotAllowed
    RadioReadiness.LocationOff -> ScanProblem.LocationOff
    RadioReadiness.Ready -> null
}

sealed interface Connection<out T> {
    data class Open<out T>(val value: T) : Connection<T>
    data class Failed(val problem: ScanProblem) : Connection<Nothing>
}

interface AdapterRadio {
    fun readiness(): RadioReadiness

    fun sightings(): Flow<NearbyAdapter>

    suspend fun <T> connect(adapter: NearbyAdapter, use: suspend (ByteLink) -> T): Connection<T>
}

private val likelyAdapterNames = listOf("OBD", "ELM", "VLINK", "VGATE", "VEEPEAK", "ICAR", "V020")

internal fun NearbyAdapter.looksLikeAdapter(): Boolean {
    val letters = name?.uppercase()?.filter(Char::isLetterOrDigit) ?: return false
    return likelyAdapterNames.any { it in letters }
}
