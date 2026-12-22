package app.otto.voice

import app.otto.model.CarDetails

data class GuestCar(val said: CarDetails, val reason: GuestReason, val scan: GuestScan? = null, val given: GuestVin.LookedUp? = null) {
    val vinCheck: VinCheck
        get() = when {
            given == null -> VinCheck.NoneGiven
            scan == null -> VinCheck.NotReadYet
            scan.vin == null -> VinCheck.CarVinNotRead
            scan.vin.vin == given.vin -> VinCheck.Matches
            else -> VinCheck.Differs
        }

    val vin: GuestVin.LookedUp?
        get() = when (vinCheck) {
            VinCheck.NoneGiven, VinCheck.Differs -> scan?.vin
            VinCheck.NotReadYet, VinCheck.CarVinNotRead -> given
            VinCheck.Matches -> scan?.vin?.takeIf { it.decoded != null } ?: given
        }

    val details: CarDetails
        get() {
            val decoded = vin?.decoded ?: return said
            return if (said.make.sameNameOrUnsaid(listOf(decoded.make))) decoded.orElse(said) else decoded
        }

    val spoken: String? get() = details.spoken

    val holdsACar: Boolean get() = said != CarDetails.None || given != null || scan != null

    fun scanned(scan: GuestScan): GuestCar = copy(scan = scan)

    fun retold(heard: CarDetails, reason: GuestReason, given: GuestVin.LookedUp?): GuestCar? {
        val fits = heard.fits(listOfNotNull(said, this.given?.decoded, scan?.vin?.decoded))
        val sameCar = when {
            given == null -> fits
            given.vin == this.given?.vin || given.vin == scan?.vin?.vin -> true
            else -> this.given == null && fits
        }
        return if (sameCar) copy(said = if (heard.fits(listOf(said))) heard.orElse(said) else heard, reason = reason, given = given ?: this.given) else null
    }

    companion object {
        val NoDetails = GuestCar(CarDetails.None, GuestReason.Other)
    }
}

enum class VinCheck { NoneGiven, NotReadYet, CarVinNotRead, Matches, Differs }

internal val CarDetails.spoken: String? get() = listOfNotNull(year?.toString(), make, model).joinToString(" ").ifEmpty { null }
