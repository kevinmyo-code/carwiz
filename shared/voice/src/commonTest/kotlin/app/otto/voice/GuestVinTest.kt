package app.otto.voice

import app.otto.model.Build
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.DecodeWarning
import app.otto.model.Gearbox
import app.otto.model.Plant
import app.otto.model.Transmission
import app.otto.model.Units
import app.otto.model.Vin
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class GuestVinTest {
    private val garage = FakeCarTools(snapshot = gtiWithACatalystCode, adapter = AdapterSeen.ConnectedNow("OBDLink CX"))
    private val issues = KnownIssues(FakeVehicleKnowledge())
    private val adVin = Vin.parse("1HGCM82633A004352")!!
    private val otherVin = Vin.parse("1HGCM82633A004353")!!
    private val accord = CarDetails("Honda", "Accord", 2003, null, null, Build(trim = "EX", transmission = Transmission(Gearbox.Automatic, 5), plant = Plant("Marysville", "Ohio")))
    private val camry = CarDetails("Toyota", "Camry", 2017, null, null)
    private val scan = GuestScan(
        at = Instant.parse("2026-12-14T15:00:00Z"),
        vin = lookedUp(camry),
        codes = listOf(CarCode("P0300", "Random/multiple cylinder misfire detected")),
        storedCodesRead = true,
        notRead = emptyList(),
        frame = StoredFrame.NoneStored,
        odometer = GuestOdometer.Kilometres(98_548.0),
    )
    private val reads = FakeGuestReads(GuestRead.Read(scan)).apply { answers = { GuestVin.LookedUp(it, VinLookup.Decoded(accord)) } }
    private val tools = CallCarTools(garage, reads, { TimeZone.UTC })

    private suspend fun another(vararg arguments: Pair<String, String>): String =
        tools.run(ModelEvent.ToolCall("use_another_car", mapOf(*arguments)), issues).told

    private suspend fun connect(): String = tools.run(ModelEvent.ToolCall("connect_adapter", emptyMap()), issues).told

    private suspend fun garageCar() = tools.run(ModelEvent.ToolCall("use_garage_car", emptyMap()), issues)

    private fun facts() = OttoBrief.facts(tools.car(), tools.adapter(), "", Recall.Off, Units.UsCustomary, TimeZone.UTC)

    private fun guest() = assertIs<CarSnapshot.Guest>(tools.car()).guest

    @Test
    fun aSpokenVinIsLookedUpAndItsCarBecomesTheGuestCar() = runTest {
        val told = another("vin" to "1hg cm8-2633a 004352", "reason" to "buying")
        assertEquals(listOf(adVin), reads.lookedUp)
        assertEquals(accord, tools.car().details)
        assertContains(told, "This call is now about the guest car, 2003 Honda Accord, a car the user may buy.")
        assertContains(told, "Its make, model, and year come from the VIN the user gave.")
        assertContains(facts(), "- Guest car (a car the user may buy, not in the garage): 2003 Honda Accord, decoded from the VIN the user gave; no scans.")
        assertContains(facts(), "- Build: EX trim, 5-speed automatic transmission, built in Marysville, Ohio.")
        assertEquals(VinCheck.NotReadYet, guest().vinCheck)
    }

    @Test
    fun aVinWithTheWrongCharactersIsNotLookedUpButTheOtherDetailsStillSwitchTheCar() = runTest {
        val short = another("make" to "Honda", "vin" to "1HGCM82633A00435", "reason" to "buying")
        assertContains(short, "This call is now about the guest car, Honda, a car the user may buy.")
        assertContains(short, "a VIN has 17 letters and digits and never I, O, or Q, and 16 came through. Ask the user to check it")
        assertContains(another("vin" to "1HGCM82633A00435O"), "this one holds a character that no VIN has. Ask the user to check it")
        assertEquals(emptyList(), reads.lookedUp)
        assertEquals("Honda", tools.car().details.make)
        assertEquals(VinCheck.NoneGiven, guest().vinCheck)
    }

    @Test
    fun aFailedLookupAnUnknownVinAndAWarningAreEachSaidPlainly() = runTest {
        val said = mapOf(
            VinLookup.Failed(VinLookupProblem.Unreachable) to "could not be looked up just now, because NHTSA could not be reached, so nothing is known from it.",
            VinLookup.Failed(VinLookupProblem.BadAnswer) to "could not be looked up just now, because NHTSA gave no usable answer, so nothing is known from it.",
            VinLookup.UnknownVin to "knows no car with the VIN the user gave.",
            VinLookup.Decoded(accord, setOf(DecodeWarning.CheckDigitWrong)) to "the VIN's check digit does not match the rest of it.",
        )
        said.forEach { (lookup, words) ->
            reads.answers = { GuestVin.LookedUp(it, lookup) }
            assertContains(another("make" to "Honda", "vin" to adVin.value), words)
            assertContains(facts(), words)
            assertEquals("Honda", tools.car().details.make)
            assertEquals(lookup, guest().given?.lookup)
            another("make" to "Ford", "model" to "Focus")
        }
    }

    @Test
    fun aDoubtfulOrUnknownVinAsksTheUserToCheckItAndAGoodOneDoesNot() = runTest {
        val check = "Ask the user to check the VIN they gave"
        assertFalse(check in another("vin" to adVin.value))
        reads.answers = { GuestVin.LookedUp(it, VinLookup.UnknownVin) }
        assertContains(another("vin" to otherVin.value), check)
        reads.answers = { GuestVin.LookedUp(it, VinLookup.Decoded(accord, setOf(DecodeWarning.CheckDigitWrong))) }
        assertContains(another("vin" to adVin.value), check)
    }

    @Test
    fun aLookupThatNeverAnswersEndsInsideTheToolLimitAndSaysSo() = runTest {
        reads.answers = {
            delay(5.minutes)
            error("nobody waits this long")
        }
        val started = testScheduler.timeSource.markNow()
        val told = another("make" to "Honda", "vin" to adVin.value)
        assertTrue(started.elapsedNow().inWholeMilliseconds < TOOL_TIMEOUT_MS, "${started.elapsedNow()}")
        assertContains(told, "because NHTSA took too long to answer")
        assertEquals("Honda", tools.car().details.make)
    }

    @Test
    fun aVinAlreadyLookedUpIsNotSentAgainButAFailedOneIsTriedAgain() = runTest {
        reads.answers = { GuestVin.LookedUp(it, VinLookup.Failed(VinLookupProblem.Unreachable)) }
        another("vin" to adVin.value)
        reads.answers = { GuestVin.LookedUp(it, VinLookup.Decoded(accord)) }
        another("vin" to adVin.value)
        another("vin" to adVin.value, "reason" to "buying")
        assertEquals(listOf(adVin, adVin), reads.lookedUp)
        assertEquals(accord, tools.car().details)
        assertEquals(GuestReason.Buying, guest().reason)
    }

    @Test
    fun namingTheCarAfterItsLookupFailedKeepsTheVinToCompare() = runTest {
        reads.answers = { GuestVin.LookedUp(it, VinLookup.Failed(VinLookupProblem.Unreachable)) }
        another("vin" to adVin.value, "reason" to "buying")
        another("make" to "Honda", "model" to "Accord")
        assertEquals(adVin, guest().given?.vin)
        connect()
        assertEquals(VinCheck.Differs, guest().vinCheck)
    }

    @Test
    fun aVinTheCarConfirmsMatches() = runTest {
        reads.next = GuestRead.Read(scan.copy(vin = lookedUp(accord, vin = adVin)))
        another("vin" to adVin.value, "reason" to "buying")
        assertContains(connect(), "The VIN the adapter read from this car is the VIN the user gave.")
        assertEquals(VinCheck.Matches, guest().vinCheck)
        assertContains(facts(), "2003 Honda Accord, decoded from its VIN; scanned just now")
        assertFalse("Lead with this" in facts(), facts())
    }

    @Test
    fun aVinThatDiffersLeadsTheFactsAndTheReadBelongsToTheCarsOwnVin() = runTest {
        another("vin" to adVin.value, "reason" to "buying")
        val told = connect()
        val lines = facts().lines()
        val car = lines.indexOfFirst { it.startsWith("- Guest car (a car the user may buy") }
        assertEquals("${PrePurchaseFacts.VIN_DIFFERS} ${PrePurchaseFacts.INSPECTION_IN_LEAD}", lines[car + 1])
        assertContains(lines[car], "2017 Toyota Camry, decoded from its VIN")
        assertContains(told, "is not the VIN the user gave, which belongs to a 2003 Honda Accord. Everything the adapter read belongs to the VIN the car gave.")
        assertEquals(camry, tools.car().details)
        assertFalse("Marysville" in facts(), facts())
    }

    @Test
    fun aVinThatDiffersLeadsBeforeARecentClear() = runTest {
        val cleared = PrePurchaseRead(emptyList(), emptyList(), Measured.Value(12.0), Measured.Value(3.0), MonitorTally(3, 8))
        reads.next = GuestRead.Read(scan.copy(prePurchase = cleared))
        another("vin" to adVin.value, "reason" to "buying")
        connect()
        val leads = facts().lines().filter { it.startsWith("- Lead with this") }
        assertEquals(PrePurchaseFacts.VIN_DIFFERS, leads.first())
        assertContains(leads.last(), "the codes look cleared recently")
        assertContains(leads.last(), PrePurchaseFacts.INSPECTION_IN_LEAD)
    }

    @Test
    fun aFriendsCarWithAnotherVinSaysSoWithNoWordsAboutPaying() = runTest {
        another("vin" to adVin.value, "reason" to "friend")
        connect()
        assertContains(facts(), "is not the VIN the user gave")
        assertFalse("pay" in facts() || "seller" in facts(), facts())
    }

    @Test
    fun aCarWhoseVinWasNotReadConfirmsNothingAndIsNotSaidToHaveNone() = runTest {
        reads.next = GuestRead.Read(scan.copy(vin = null))
        another("vin" to adVin.value, "reason" to "buying")
        assertContains(connect(), "The adapter could not read this car's VIN, so say you cannot confirm")
        assertEquals(VinCheck.CarVinNotRead, guest().vinCheck)
        assertEquals(accord, tools.car().details)
    }

    @Test
    fun correctingAMistypedVinToTheOneTheScanReadKeepsTheScan() = runTest {
        another("vin" to adVin.value, "reason" to "buying")
        connect()
        val told = another("vin" to carsOwnVin.value)
        assertEquals(VinCheck.Matches, guest().vinCheck)
        assertEquals(scan, guest().scan)
        assertContains(told, "The VIN the adapter read from this car is the VIN the user gave.")
        assertFalse("Lead with this" in facts(), facts())
        assertEquals(listOf(adVin), reads.lookedUp)
    }

    @Test
    fun anotherVinIsAnotherGuestCarAndTheOldScanStaysBehind() = runTest {
        another("vin" to adVin.value, "reason" to "buying")
        connect()
        val before = tools.cardOwner()
        another("vin" to otherVin.value)
        assertNull(guest().scan)
        assertEquals(otherVin, guest().given?.vin)
        assertFalse("P0300" in facts(), facts())
        assertFalse(before == tools.cardOwner())
    }

    @Test
    fun aVinGivenAfterTheReadIsComparedWithTheCars() = runTest {
        another("make" to "Toyota", "model" to "Camry", "reason" to "buying")
        connect()
        assertContains(another("vin" to adVin.value), "is not the VIN the user gave")
        assertEquals(VinCheck.Differs, guest().vinCheck)
        assertContains(facts(), PrePurchaseFacts.VIN_DIFFERS)
    }

    @Test
    fun aVinFromTheGarageIsTheUsersOwnCarAndTheCallStaysWhereItWas() = runTest {
        reads.answers = { GuestVin.OwnCar(checkNotNull(gtiWithACatalystCode.id), "GTI") }
        assertContains(another("vin" to adVin.value, "reason" to "buying"), "that VIN is the user's own GTI, from their garage. Say so. This call is about it already.")
        assertEquals(gtiWithACatalystCode, tools.car())
        assertEquals(emptyList(), reads.moves)
        another("make" to "Toyota")
        assertContains(another("vin" to adVin.value), "offer to switch with use_garage_car")
        assertEquals("Toyota", tools.car().details.make)
        reads.answers = { GuestVin.OwnCar(CarId("civic"), "Civic") }
        assertContains(another("vin" to otherVin.value), "the user opens the Civic in the garage in the app")
    }

    @Test
    fun noAnswerOrFactHoldsAVin() = runTest {
        val told = listOf(another("vin" to adVin.value, "reason" to "buying"), connect(), another("vin" to "1HGCM82633A00435"), another("vin" to otherVin.value))
        val vins = listOf(adVin.value, otherVin.value, carsOwnVin.value, "1HGCM82633A00435", "4352", "0001")
        (told + facts() + GuestCarFacts.lines(guest(), Units.UsCustomary, TimeZone.UTC)).forEach { words -> vins.forEach { assertFalse(it in words, words) } }
    }

    @Test
    fun theRecallsAreThoseOfTheCarTheVinDecodesTo() = runTest {
        another("vin" to adVin.value)
        assertEquals(VehicleKey.of(accord), VehicleKey.of(tools.car().details))
        assertContains(KnownIssuesGlance.of(checkNotNull(VehicleKey.of(tools.car().details)), null), "2003 Honda Accord")
    }

    @Test
    fun theDecodedCarNamedAnotherWayKeepsItsVinAndItsScan() = runTest {
        val truck = CarDetails("Ford", "F-150", 2016, null, null)
        reads.answers = { GuestVin.LookedUp(it, VinLookup.Decoded(truck)) }
        reads.next = GuestRead.Read(scan.copy(vin = lookedUp(truck, vin = adVin)))
        another("vin" to adVin.value, "reason" to "buying")
        connect()
        listOf("F150", "f 150", "F-150 Lariat", "F").forEach { model ->
            another("make" to "ford", "model" to model)
            assertEquals(VinCheck.Matches, guest().vinCheck, model)
            assertEquals("2016 Ford F-150", guest().spoken, model)
        }
    }

    @Test
    fun namingTheAdsCarAfterAMismatchKeepsTheMismatch() = runTest {
        another("vin" to adVin.value, "reason" to "buying")
        connect()
        another("make" to "Honda", "model" to "Accord")
        assertEquals(VinCheck.Differs, guest().vinCheck)
        another("make" to "Toyota", "model" to "Camry")
        assertEquals(VinCheck.Differs, guest().vinCheck)
        assertEquals("2017 Toyota Camry", guest().spoken)
    }

    @Test
    fun anotherModelOfTheSameMakeIsANewCar() = runTest {
        listOf("Civic", "Acc", "Accordion").forEach { model ->
            another("vin" to adVin.value, "reason" to "buying")
            another("make" to "Honda", "model" to model)
            assertEquals(VinCheck.NoneGiven, guest().vinCheck, model)
            assertEquals("Honda $model", guest().spoken)
        }
    }

    @Test
    fun comingBackToTheCheckedCarKeepsItsVinItsScanAndItsReason() = runTest {
        another("vin" to adVin.value, "reason" to "buying")
        connect()
        val checked = guest()
        garageCar()
        another("make" to "Honda", "model" to "Accord")
        assertEquals(checked.given, guest().given)
        assertEquals(checked.scan, guest().scan)
        assertEquals(GuestReason.Buying, guest().reason)
        garageCar()
        another("make" to "Ford", "model" to "Focus")
        assertEquals(GuestCar(CarDetails("Ford", "Focus", null, null, null), GuestReason.Buying), guest())
    }

    @Test
    fun afterTheUsersOwnCarTheGuestHasNoLiveDataUntilItIsReadAgain() = runTest {
        another("vin" to adVin.value, "reason" to "buying")
        connect()
        assertFalse(tools.live().state == LiveState.Guest)
        garageCar()
        another("make" to "Honda", "model" to "Accord")
        assertEquals(LiveState.Guest, tools.live().state)
        assertEquals(CallCarTools.NOT_READ, tools.run(ModelEvent.ToolCall("summarize_live_data", emptyMap()), issues).told)
        connect()
        assertFalse(tools.live().state == LiveState.Guest)
    }
}
