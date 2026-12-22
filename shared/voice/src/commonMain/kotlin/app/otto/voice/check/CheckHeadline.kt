package app.otto.voice.check

import app.otto.model.Vin
import app.otto.voice.BmwEngineCodes
import app.otto.voice.CarCode
import app.otto.voice.ClearCheck
import app.otto.voice.GuestCar
import app.otto.voice.GuestChecklist
import app.otto.voice.GuestScan
import app.otto.voice.PrePurchaseRead
import app.otto.voice.RecentClear
import app.otto.voice.VehicleKey
import app.otto.voice.VinCheck
import app.otto.voice.VinLookup
import app.otto.voice.VinLookupProblem
import app.otto.voice.permanentOnly

sealed interface CheckHeadline {
    val isAlarm: Boolean

    data class VinsDiffer(val typed: Vin, val fromCar: Vin) : CheckHeadline {
        override val isAlarm = true
    }

    data class PermanentCodes(val codes: List<CarCode>) : CheckHeadline {
        override val isAlarm = true
    }

    data class ClearedRecently(val since: SinceClear) : CheckHeadline {
        override val isAlarm = true
    }

    data class ActiveCodes(val codes: List<CarCode>) : CheckHeadline {
        override val isAlarm get() = codes.any { !it.pendingOnly }
    }

    data object CodesNotRead : CheckHeadline {
        override val isAlarm = false
    }

    data object VinUnknown : CheckHeadline {
        override val isAlarm = false
    }

    data class LookupFailed(val why: VinLookupProblem) : CheckHeadline {
        override val isAlarm = false
    }

    data class RecallsToCheck(val recalls: Int, val vehicle: VehicleKey) : CheckHeadline {
        override val isAlarm = false
    }

    data object StillLooking : CheckHeadline {
        override val isAlarm = false
    }

    data class NothingFound(val carRead: Boolean, val complete: Boolean) : CheckHeadline {
        override val isAlarm = false
    }

    companion object {
        internal fun of(guest: GuestCar, model: ModelRecord): CheckHeadline = worstFirst(guest, model).firstNotNullOf { it() }

        private fun worstFirst(guest: GuestCar, model: ModelRecord): List<() -> CheckHeadline?> = listOf(
            { vinsDiffer(guest) },
            { permanent(guest) },
            { cleared(guest) },
            { guest.scan?.let(::codes) },
            { lookupTrouble(guest) },
            { (model as? ModelRecord.Found)?.takeIf { it.recalls > 0 }?.let { RecallsToCheck(it.recalls, it.vehicle) } },
            { StillLooking.takeIf { model is ModelRecord.Looking } },
            { NothingFound(carRead = guest.scan != null, complete = model is ModelRecord.Found && guest.scan?.let { guest.readAll(it) } != false) },
        )

        private fun vinsDiffer(guest: GuestCar): VinsDiffer? {
            val typed = guest.given ?: return null
            val fromCar = guest.scan?.vin ?: return null
            return VinsDiffer(typed.vin, fromCar.vin).takeIf { guest.vinCheck == VinCheck.Differs }
        }

        private fun permanent(guest: GuestCar): PermanentCodes? =
            guest.prePurchase?.let(::permanentOnly)?.takeIf { it.isNotEmpty() }?.let(::PermanentCodes)

        private fun cleared(guest: GuestCar): ClearedRecently? = guest.prePurchase?.let(::recentClear)?.let(::ClearedRecently)

        private fun codes(scan: GuestScan): CheckHeadline? {
            val active = ActiveCodes(scan.foundCodes.orEmpty())
            return when {
                active.isAlarm -> active
                !scan.storedCodesRead -> CodesNotRead
                else -> active.takeIf { it.codes.isNotEmpty() }
            }
        }

        private fun lookupTrouble(guest: GuestCar): CheckHeadline? = when (val lookup = guest.vin?.lookup) {
            VinLookup.UnknownVin -> VinUnknown
            is VinLookup.Failed -> LookupFailed(lookup.why)
            is VinLookup.Decoded, null -> null
        }

        private val GuestCar.prePurchase: PrePurchaseRead? get() = scan?.prePurchase?.takeIf { checksBeforeBuying }

        private val GuestCar.checksBeforeBuying: Boolean get() = reason.checklist == GuestChecklist.PrePurchase

        private fun GuestCar.readAll(scan: GuestScan): Boolean =
            scan.notRead.isEmpty() && scan.bmwCodes !is BmwEngineCodes.NotRead && (!checksBeforeBuying || prePurchase?.let { (RecentClear.check(it) as? ClearCheck.NoSigns)?.partial == false } == true)
    }
}
