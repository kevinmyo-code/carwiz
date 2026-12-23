package app.otto.voice.check

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.voice.FakeGuestReads
import app.otto.voice.FakeVehicleKnowledge
import app.otto.voice.GuestCar
import app.otto.voice.GuestChecklist
import app.otto.voice.GuestRead
import app.otto.voice.GuestReason
import app.otto.voice.GuestVin
import app.otto.voice.KnowledgeLookup
import app.otto.voice.NextGuest
import app.otto.voice.SetupStage
import app.otto.voice.SetupStop
import app.otto.voice.VehicleKey
import app.otto.voice.VehicleKnowledge
import app.otto.voice.VinCheck
import app.otto.voice.VinLookup
import app.otto.voice.VinLookupProblem
import app.otto.voice.lookedUp
import app.otto.voice.m3Pack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CarCheckerTest {
    private val honda = VehicleKey("Honda", "Accord", 2003)
    private val reads = FakeGuestReads(GuestRead.Read(cleanScan)).apply { answers = { lookedUp(if (it == adVin) accord else camry, vin = it) } }
    private val logged = mutableListOf<String>()

    private fun TestScope.checker(knowledge: VehicleKnowledge = FakeVehicleKnowledge(KnowledgeLookup.Found(m3Pack))) =
        CarChecker(backgroundScope, reads, knowledge) { logged += it }

    private fun CarChecker.lookUp(vin: String) {
        type(vin)
        lookUp()
    }

    private fun CarChecker.known() = assertIs<CarCheck.Known>(state.value)

    private fun CarChecker.asking() = assertIs<CarCheck.Asking>(state.value)

    @Test
    fun aTypedVinNamesTheCarAndCountsItsModelsRecalls() = runTest {
        val checker = checker()
        checker.lookUp("1hg cm8-2633a 004352")
        runCurrent()
        val known = checker.known()
        assertEquals(accord, known.guest.details)
        assertEquals(GuestReason.Buying, known.guest.reason)
        assertNull(known.entry)
        val record = ModelRecord.Found(honda, recalls = 1, complaints = listOf(ComplaintCount("Engine", 12), ComplaintCount("Air bags", 7)))
        assertEquals(record, known.model)
        assertEquals(CheckHeadline.RecallsToCheck(1, honda), known.headline)
        assertEquals(known.guest, checker.guest)
    }

    @Test
    fun badVinTextIsNotLookedUp() = runTest {
        val checker = checker()
        checker.lookUp("1HGCM82633A00435")
        runCurrent()
        assertEquals(VinEntry("1HGCM82633A00435", VinTrouble.NotAVin(16)), checker.asking().entry)
        assertEquals(emptyList(), reads.lookedUp)
        checker.type("1HGCM82633A004352")
        assertNull(checker.asking().entry.trouble)
    }

    @Test
    fun aLateLookupNeverLandsOnANewerCheck() = runTest {
        val late = CompletableDeferred<GuestVin>()
        reads.answers = { if (it == adVin) late.await() else lookedUp(camry, vin = it) }
        val checker = checker()
        checker.lookUp(adVin.value)
        runCurrent()
        assertEquals(CheckStep.LookingUp(adVin), checker.state.value.step)
        checker.startOver()
        checker.lookUp(dashVin.value)
        runCurrent()
        late.complete(lookedUp(accord, vin = adVin))
        runCurrent()
        assertEquals(camry, checker.known().guest.details)
    }

    @Test
    fun aLateReadNeverLandsOnANewerCheck() = runTest {
        val late = CompletableDeferred<GuestRead>()
        reads.onRead = { late.await() }
        val checker = checker()
        checker.read()
        runCurrent()
        assertEquals(CheckStep.Reading, checker.state.value.step)
        checker.startOver()
        late.complete(GuestRead.Read(cleanScan))
        runCurrent()
        assertEquals(CarCheck.Asking(turn = 1), checker.state.value)
    }

    @Test
    fun aSlowReadIsAskedForUntilItEnds() = runTest {
        val stages = ArrayDeque(listOf(GuestRead.StillTrying(SetupStage.Searching), GuestRead.StillTrying(SetupStage.Reading), GuestRead.Read(cleanScan)))
        reads.onRead = { stages.removeFirst() }
        val checker = checker()
        checker.read()
        runCurrent()
        assertEquals(cleanScan, checker.known().guest.scan)
        assertEquals(List(3) { GuestChecklist.PrePurchase }, reads.checklists)
    }

    @Test
    fun aVinTypedBeforeTheReadIsLookedUpFirstAndCompared() = runTest {
        reads.next = GuestRead.Read(cleanScan.copy(vin = lookedUp(camry, vin = dashVin)))
        val checker = checker()
        checker.type(adVin.value)
        checker.read()
        runCurrent()
        assertEquals(CheckHeadline.VinsDiffer(typed = adVin, fromCar = dashVin), checker.known().headline)
        checker.fixVin()
        assertEquals(VinEntry(adVin.value), checker.known().entry)
        checker.lookUp(dashVin.value)
        runCurrent()
        assertEquals(VinCheck.Matches, checker.known().guest.vinCheck)
        assertNull(checker.known().entry)
        assertEquals(1, reads.reads)
    }

    @Test
    fun theUsersOwnCarIsNamedAndNeverChecked() = runTest {
        reads.answers = { GuestVin.OwnCar(CarId("gti"), "GTI") }
        reads.next = GuestRead.OwnCar(CarId("gti"), "GTI", codes = emptyList())
        val checker = checker()
        checker.lookUp(adVin.value)
        runCurrent()
        assertEquals(VinTrouble.OwnCar(CarId("gti"), "GTI"), checker.asking().entry.trouble)
        checker.type("")
        checker.read()
        runCurrent()
        assertEquals(CheckStep.ReadOwnCar(CarId("gti"), "GTI"), checker.asking().step)
        assertEquals(GuestCar.NoDetails, checker.guest)
    }

    @Test
    fun anAdapterLastInTheUsersCarIsReadOnlyAfterAYes() = runTest {
        reads.next = GuestRead.Read(cleanScan)
        reads.ownCarInDoubt = "Truck"
        val checker = checker()
        checker.read()
        runCurrent()
        assertEquals(CheckStep.LastInOwnCar("Truck"), checker.asking().step)
        checker.closeNotice()
        checker.read()
        runCurrent()
        assertEquals(CheckStep.LastInOwnCar("Truck"), checker.asking().step)
        checker.read()
        runCurrent()
        assertEquals(cleanScan, checker.known().guest.scan)
    }

    @Test
    fun aReadThatStopsSaysWhyAndKeepsTheVin() = runTest {
        reads.next = GuestRead.Stopped(SetupStop.NoAdapterFound)
        val checker = checker()
        checker.lookUp(adVin.value)
        runCurrent()
        checker.read()
        runCurrent()
        assertEquals(CheckStep.ReadStopped(SetupStop.NoAdapterFound), checker.known().step)
        assertEquals(accord, checker.known().guest.details)
        checker.closeNotice()
        assertEquals(CheckStep.Waiting, checker.known().step)
    }

    @Test
    fun aReadThatBreaksEndsAsAStop() = runTest {
        reads.onRead = { error("the radio broke") }
        val checker = checker()
        checker.read()
        runCurrent()
        assertIs<CheckStep.ReadStopped>(checker.state.value.step)
    }

    @Test
    fun aLookupThatHangsFailsAndCanBeTriedAgain() = runTest {
        reads.answers = { awaitCancellation() }
        val checker = checker()
        checker.lookUp(adVin.value)
        testScheduler.advanceTimeBy(30_000)
        runCurrent()
        assertEquals(CheckHeadline.LookupFailed(VinLookupProblem.TooSlow), checker.known().headline)
        reads.answers = { lookedUp(accord, vin = it) }
        checker.lookUpAgain()
        runCurrent()
        assertEquals(accord, checker.known().guest.details)
    }

    @Test
    fun aFailedLookupOfTheVinTheCarGaveIsTriedAgainForTheCar() = runTest {
        reads.next = GuestRead.Read(cleanScan.copy(vin = GuestVin.LookedUp(adVin, VinLookup.Failed(VinLookupProblem.Unreachable))))
        val checker = checker()
        checker.read()
        runCurrent()
        checker.lookUpAgain()
        runCurrent()
        assertEquals(cleanScan, checker.known().guest.scan)
        assertNull(checker.known().guest.given)
    }

    @Test
    fun aModelLookupThatFailsIsAskedAgain() = runTest {
        val knowledge = FakeVehicleKnowledge(KnowledgeLookup.Unavailable("no network"), askedAgain = KnowledgeLookup.Found(m3Pack))
        val checker = checker(knowledge)
        checker.lookUp(adVin.value)
        runCurrent()
        assertEquals(ModelRecord.Failed(honda), checker.known().model)
        checker.askModelAgain()
        runCurrent()
        assertIs<ModelRecord.Found>(checker.known().model)
    }

    @Test
    fun aCallKnowsWhatWasPickedAndWhatItLearnsShowsHere() = runTest {
        val checker = checker()
        assertEquals(GuestCar.NoDetails, checker.guest)
        checker.pick(GuestReason.Friend)
        assertEquals(GuestCar(CarDetails.None, GuestReason.Friend), checker.guest)
        checker.type("1HG")
        checker.change { NextGuest(it.copy(given = lookedUp(accord, vin = adVin)), sameCar = true) }
        runCurrent()
        assertEquals(accord, checker.known().guest.details)
        assertNull(checker.known().entry)
        assertIs<ModelRecord.Found>(checker.known().model)
        checker.change { NextGuest(GuestCar(camry, GuestReason.Buying), sameCar = false) }
        assertEquals(camry, checker.known().guest.details)
        assertEquals(1, checker.known().turn)
    }

    @Test
    fun aReadThatACallFinishedFirstIsNotOverwritten() = runTest {
        val late = CompletableDeferred<GuestRead>()
        reads.onRead = { late.await() }
        val checker = checker()
        checker.read()
        runCurrent()
        checker.change { NextGuest(it.scanned(cleanScan.copy(codes = listOf(misfire))), sameCar = true) }
        late.complete(GuestRead.Read(cleanScan))
        runCurrent()
        assertEquals(listOf(misfire), checker.known().guest.scan?.codes)
    }

    @Test
    fun startingOverForgetsEverything() = runTest {
        val checker = checker()
        checker.pick(GuestReason.Friend)
        checker.lookUp(adVin.value)
        runCurrent()
        checker.read()
        runCurrent()
        checker.startOver()
        assertEquals(CarCheck.Asking(turn = 1), checker.state.value)
        assertEquals(GuestCar.NoDetails, checker.guest)
    }

    @Test
    fun theLogNeverNamesTheCar() = runTest {
        val checker = checker()
        checker.lookUp(adVin.value)
        runCurrent()
        checker.read()
        runCurrent()
        assertFalse(logged.any { line -> listOf(adVin.value, "Honda", "Accord", "2003").any { it in line } }, "$logged")
        assertFalse(logged.isEmpty())
    }

    @Test
    fun badVinTextIsNotClearedByAReadAndNothingIsRead() = runTest {
        val checker = checker()
        checker.type("1HGCM82633A00435")
        checker.read()
        runCurrent()
        assertEquals(VinEntry("1HGCM82633A00435", VinTrouble.NotAVin(16)), checker.asking().entry)
        assertEquals(0, reads.reads)
        checker.type("  ")
        checker.read()
        runCurrent()
        assertEquals(cleanScan, checker.known().guest.scan)
    }

    @Test
    fun aVinGivenOnTheCallDuringAReadKeepsTheRead() = runTest {
        val late = CompletableDeferred<GuestRead>()
        reads.onRead = { late.await() }
        val checker = checker()
        checker.read()
        runCurrent()
        checker.change { NextGuest(it.copy(given = lookedUp(accord, vin = adVin)), sameCar = true) }
        assertEquals(CheckStep.Reading, checker.known().step)
        late.complete(GuestRead.Read(cleanScan))
        runCurrent()
        assertEquals(VinCheck.Matches, checker.known().guest.vinCheck)
        assertEquals(CheckStep.Waiting, checker.known().step)
    }
}
