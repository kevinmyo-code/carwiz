package app.otto.voice.check

import app.otto.model.CarDetails
import app.otto.voice.BmwEngineCodes
import app.otto.voice.CarCode
import app.otto.voice.GuestCar
import app.otto.voice.GuestReason
import app.otto.voice.GuestScan
import app.otto.voice.GuestVin
import app.otto.voice.Measured
import app.otto.voice.VehicleKey
import app.otto.voice.VinLookup
import app.otto.voice.VinLookupProblem
import app.otto.voice.lookedUp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CheckHeadlineTest {
    private val honda = VehicleKey("Honda", "Accord", 2003)
    private val sixRecalls = ModelRecord.Found(honda, recalls = 6, complaints = emptyList())
    private val noRecalls = sixRecalls.copy(recalls = 0)
    private val typed = lookedUp(accord, vin = adVin)
    private val permanent = clearedLastWeek.copy(permanent = listOf(misfire))

    private fun headline(
        scan: GuestScan? = cleanScan,
        model: ModelRecord = sixRecalls,
        given: GuestVin.LookedUp? = typed,
        reason: GuestReason = GuestReason.Buying,
    ): CheckHeadline = CarCheck.Known(0, GuestCar(CarDetails.None, reason, scan, given), model).headline

    @Test
    fun theWorstThingFoundIsTheHeadline() {
        val everythingWrong = cleanScan.copy(vin = lookedUp(camry, vin = dashVin), codes = listOf(misfire), prePurchase = permanent)
        assertEquals(CheckHeadline.VinsDiffer(typed = adVin, fromCar = dashVin), headline(everythingWrong))
        val sameVin = everythingWrong.copy(vin = typed)
        assertEquals(CheckHeadline.PermanentCodes(listOf(misfire)), headline(sameVin))
        val noPermanent = sameVin.copy(prePurchase = clearedLastWeek)
        assertEquals(CheckHeadline.ClearedRecently(SinceClear.Driven(19.0, atLeast = false)), headline(noPermanent))
        val clearedLong = noPermanent.copy(prePurchase = clearedLongAgo)
        assertEquals(CheckHeadline.ActiveCodes(listOf(misfire)), headline(clearedLong))
        val noCodes = clearedLong.copy(codes = emptyList())
        assertEquals(CheckHeadline.RecallsToCheck(6, honda), headline(noCodes))
        assertEquals(CheckHeadline.NothingFound(carRead = true, complete = true), headline(noCodes, noRecalls))
    }

    @Test
    fun onlyAMismatchAndTheCarsOwnFaultsAreAlarms() {
        assertTrue(headline(cleanScan.copy(vin = lookedUp(camry, vin = dashVin))).isAlarm)
        assertTrue(headline(cleanScan.copy(prePurchase = permanent)).isAlarm)
        assertTrue(headline(cleanScan.copy(prePurchase = clearedLastWeek)).isAlarm)
        assertTrue(headline(cleanScan.copy(codes = listOf(misfire))).isAlarm)
        assertFalse(headline(cleanScan.copy(codes = listOf(CarCode("P0171", "System too lean", pendingOnly = true)))).isAlarm)
        assertFalse(headline().isAlarm)
        assertFalse(headline(scan = null, model = noRecalls).isAlarm)
    }

    @Test
    fun aReadWithoutTheCodesSaysSoBeforeTheRecalls() {
        assertEquals(CheckHeadline.CodesNotRead, headline(cleanScan.copy(codes = null, storedCodesRead = false)))
    }

    @Test
    fun aPendingCodeAloneNeverHidesUnreadStoredCodesButAFaultStillLeads() {
        val pending = CarCode("P0171", "System too lean", pendingOnly = true)
        val unread = cleanScan.copy(codes = listOf(pending), storedCodesRead = false)
        assertEquals(CheckHeadline.CodesNotRead, headline(unread))
        assertTrue(unread.missesStoredCodes)
        val withAFault = unread.copy(bmwCodes = BmwEngineCodes.Read(listOf(misfire)))
        assertEquals(CheckHeadline.ActiveCodes(listOf(pending, misfire)), headline(withAFault))
        assertTrue(withAFault.missesStoredCodes)
        assertEquals(CheckHeadline.ActiveCodes(listOf(pending)), headline(unread.copy(storedCodesRead = true)))
        assertFalse(cleanScan.missesStoredCodes)
    }

    @Test
    fun aVinNobodyCouldLookUpIsNeverNothingFound() {
        assertEquals(CheckHeadline.VinUnknown, headline(null, ModelRecord.CarUnknown, GuestVin.LookedUp(adVin, VinLookup.UnknownVin)))
        val tooSlow = GuestVin.LookedUp(adVin, VinLookup.Failed(VinLookupProblem.TooSlow))
        assertEquals(CheckHeadline.LookupFailed(VinLookupProblem.TooSlow), headline(null, ModelRecord.CarUnknown, tooSlow))
    }

    @Test
    fun nothingFoundIsCompleteOnlyWhenEveryPartWasRead() {
        val unread = listOf(
            headline(cleanScan, ModelRecord.Failed(honda)),
            headline(cleanScan, ModelRecord.NotListed(honda)),
            headline(cleanScan.copy(notRead = listOf("permanent codes")), noRecalls),
            headline(cleanScan.copy(prePurchase = null), noRecalls),
            headline(cleanScan.copy(prePurchase = clearedLongAgo.copy(warmUpsSinceCleared = Measured.Failed("no answer"))), noRecalls),
        )
        unread.forEach { assertEquals(CheckHeadline.NothingFound(carRead = true, complete = false), it) }
        assertEquals(CheckHeadline.NothingFound(carRead = false, complete = true), headline(null, noRecalls))
        assertEquals(CheckHeadline.StillLooking, headline(null, ModelRecord.Looking(honda)))
    }

    @Test
    fun aFriendsCarIsNotJudgedByHowLongAgoItsCodesWereCleared() {
        val cleared = cleanScan.copy(prePurchase = clearedLastWeek)
        assertEquals(CheckHeadline.NothingFound(carRead = true, complete = true), headline(cleared, noRecalls, reason = GuestReason.Friend))
    }

    @Test
    fun aBmwsOwnCodesCountAsCodes() {
        val shadow = CarCode("2C57", "Charging pressure control")
        val bmw = cleanScan.copy(codes = null, storedCodesRead = false, bmwCodes = BmwEngineCodes.Read(listOf(shadow)))
        assertEquals(CheckHeadline.ActiveCodes(listOf(shadow)), headline(bmw))
    }

    @Test
    fun modelsAreCountedAsPeopleSayThem() {
        assertEquals("2003 Accords", honda.several)
        assertEquals("2012 Focus", VehicleKey("Ford", "Focus", 2012).several)
    }

    @Test
    fun theShortNameIsTheYearAndTheModel() {
        val known = CarCheck.Known(0, GuestCar(CarDetails.None, GuestReason.Buying, given = typed), sixRecalls)
        assertEquals("2003 Accord", known.shortName)
        assertEquals("2003 Honda Accord", known.name)
    }
}
