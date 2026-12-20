package app.otto.garage

import app.otto.obd.BmwCode
import app.otto.obd.BmwFault
import app.otto.obd.BmwFaultService
import app.otto.obd.BmwFaults
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface BmwFaultsRecord {
    fun faults(): BmwFaults?

    @Serializable
    @SerialName("read")
    data class Read(val service: String, val faults: List<BmwFaultRecord>) : BmwFaultsRecord {
        override fun faults(): BmwFaults? {
            val parsed = BmwFaultService.entries.firstOrNull { it.name == service } ?: return null
            return BmwFaults.Read(parsed, faults.map { it.fault() ?: return null })
        }
    }

    @Serializable
    @SerialName("adapterCannotAddress")
    data object AdapterCannotAddress : BmwFaultsRecord {
        override fun faults() = BmwFaults.AdapterCannotAddress
    }

    @Serializable
    @SerialName("dmeSilent")
    data object DmeSilent : BmwFaultsRecord {
        override fun faults() = BmwFaults.DmeSilent
    }

    @Serializable
    @SerialName("dmeRefused")
    data object DmeRefused : BmwFaultsRecord {
        override fun faults() = BmwFaults.DmeRefused
    }

    companion object {
        fun of(faults: BmwFaults): BmwFaultsRecord = when (faults) {
            is BmwFaults.Read -> Read(faults.service.name, faults.faults.map { BmwFaultRecord(it.code.value, it.status) })
            BmwFaults.AdapterCannotAddress -> AdapterCannotAddress
            BmwFaults.DmeSilent -> DmeSilent
            BmwFaults.DmeRefused -> DmeRefused
        }
    }
}

@Serializable
internal data class BmwFaultRecord(val code: String, val status: Int) {
    fun fault(): BmwFault? = BmwCode.parse(code)?.let { BmwFault(it, status) }
}
