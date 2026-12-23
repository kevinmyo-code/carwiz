package app.otto.voice.check

import app.otto.model.CarDetails
import app.otto.voice.GuestCar
import app.otto.voice.GuestReason
import app.otto.voice.GuestScan
import app.otto.voice.GuestVin
import app.otto.voice.VinLookup
import app.otto.voice.VinLookupProblem
import app.otto.voice.lookedUp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CheckEditingTest {
    private val unknown = GuestVin.LookedUp(adVin, VinLookup.UnknownVin)
    private val failed = GuestVin.LookedUp(adVin, VinLookup.Failed(VinLookupProblem.Unreachable))

    private fun known(given: GuestVin.LookedUp?, scan: GuestScan? = null, entry: VinEntry? = null, step: CheckStep = CheckStep.Waiting) =
        CarCheck.Known(0, GuestCar(CarDetails.None, GuestReason.Buying, scan, given), ModelRecord.CarUnknown, entry, step)

    @Test
    fun theVinIsEditedOnlyOffACallAndWhileNothingRuns() {
        assertTrue(CarCheck.Asking().canEdit(callLive = false))
        assertTrue(known(unknown).canEdit(callLive = false))
        assertFalse(CarCheck.Asking().canEdit(callLive = true))
        assertFalse(CarCheck.Asking(step = CheckStep.LookingUp(adVin)).canEdit(callLive = false))
        assertFalse(known(unknown, step = CheckStep.Reading).canEdit(callLive = false))
    }

    @Test
    fun aFailedLookupIsTriedAgainAndOnlyATypedUnknownVinIsFixed() {
        assertEquals(HeadlineFix.LookUpAgain, known(failed).headlineFix(callLive = false))
        assertEquals(HeadlineFix.FixVin, known(unknown).headlineFix(callLive = false))
        assertNull(known(given = null, cleanScan.copy(vin = unknown)).headlineFix(callLive = false))
        assertNull(known(failed).headlineFix(callLive = true))
        assertNull(known(lookedUp(accord, vin = adVin)).headlineFix(callLive = false))
    }

    @Test
    fun aMismatchIsFixedUntilTheFieldIsOpen() {
        val differs = cleanScan.copy(vin = lookedUp(camry, vin = dashVin))
        val typed = lookedUp(accord, vin = adVin)
        assertTrue(known(typed, differs).canFixMismatch(callLive = false))
        assertFalse(known(typed, differs, VinEntry(adVin.value)).canFixMismatch(callLive = false))
        assertFalse(known(typed, differs).canFixMismatch(callLive = true))
    }

    @Test
    fun theNothingFoundLineSaysWhatIsMissing() {
        fun line(carRead: Boolean, complete: Boolean, reason: GuestReason = GuestReason.Buying) = CheckHeadline.NothingFound(carRead, complete).soFar(reason)
        assertEquals(NothingSoFar.ReadBuying, line(carRead = true, complete = true))
        assertEquals(NothingSoFar.ReadHelping, line(carRead = true, complete = true, GuestReason.Friend))
        assertEquals(NothingSoFar.PartlyRead, line(carRead = true, complete = false))
        assertEquals(NothingSoFar.VinOnly, line(carRead = false, complete = true))
        assertEquals(NothingSoFar.PartlyVin, line(carRead = false, complete = false))
    }
}
