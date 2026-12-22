package app.otto.garage

import app.otto.model.CarId
import app.otto.model.DoneBy
import app.otto.model.DoneWhen
import app.otto.model.EntryDetails
import app.otto.model.EntryNote
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.Money
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceIntervals
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.datetime.LocalDate

class MaintenanceLogTest {
    private val now = at(1_800_000_000)
    private val civic = CarId("civic")
    private val corolla = CarId("corolla")
    private val garage = Garage().add(corolla, "Corolla").add(civic, "Civic")
    private val oilInMarch = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate(2026, 3, 20)), Miles(58_000), EntrySource.Call)
    private val tiresAboutTwoMonthsAgo = ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.About(2, now), mileage = null, EntrySource.Call)

    private val belt = ServiceEntry(checkNotNull(ServiceWork.Described.of("Replaced the serpentine belt")), DoneWhen.On(LocalDate(2026, 4, 2)), null, EntrySource.App)

    private fun Garage.log(id: CarId) = checkNotNull(car(id)).maintenance

    @Test
    fun aNewCarHasAnEmptyLogAndTheQuickCheckAsksEveryItem() {
        assertEquals(emptyList(), garage.log(civic).entries)
        assertEquals(ServiceItem.entries, garage.log(civic).quickCheck(now))
    }

    @Test
    fun anEntryLandsOnItsOwnCarOnly() {
        val logged = garage.logService(civic, oilInMarch)
        assertEquals(listOf(oilInMarch), logged.log(civic).entries)
        assertEquals(emptyList(), logged.log(corolla).entries)
    }

    @Test
    fun theLogListsTheNewestWorkFirstWhateverOrderItWasTold() {
        val logged = garage.logService(civic, oilInMarch).logService(civic, tiresAboutTwoMonthsAgo)
        assertEquals(listOf(tiresAboutTwoMonthsAgo, oilInMarch), logged.log(civic).newestFirst())
    }

    @Test
    fun theQuickCheckDoesNotAskAgainForAnItemAlreadyInTheLog() {
        val logged = garage.logService(civic, oilInMarch)
        assertEquals(listOf(ServiceItem.TireRotation, ServiceItem.BrakePads), logged.log(civic).quickCheck(now))
    }

    @Test
    fun aDescribedEntryJoinsTheLogAndLeavesTheQuickCheckAndTheSkipsAlone() {
        val logged = garage.serviceNotKnown(civic, ServiceItem.OilChange, now).logService(civic, belt)
        assertEquals(listOf(belt), logged.log(civic).entries)
        assertEquals(listOf(ServiceItem.TireRotation, ServiceItem.BrakePads), logged.log(civic).quickCheck(now))
        assertEquals(setOf(ServiceItem.OilChange), logged.log(civic).notKnown.keys)
    }

    @Test
    fun anItemTheUserSkippedOrDidNotKnowIsNotAskedForThirtyDays() {
        val skipped = garage.serviceNotKnown(civic, ServiceItem.BrakePads, now)
        assertEquals(listOf(ServiceItem.OilChange, ServiceItem.TireRotation), skipped.log(civic).quickCheck(now + 30.days))
        assertEquals(ServiceItem.entries, skipped.log(civic).quickCheck(now + 30.days + 1.seconds))
    }

    @Test
    fun anEntryForASkippedItemClearsTheSkip() {
        val skipped = garage.serviceNotKnown(civic, ServiceItem.OilChange, now).logService(civic, oilInMarch)
        assertEquals(emptyMap(), skipped.log(civic).notKnown)
    }

    @Test
    fun theQuickCheckOfferIsDueUntilItIsMadeAndThenNeverAgain() {
        assertEquals(true, garage.log(civic).offerDue())
        val offered = garage.quickCheckOffered(civic, now)
        assertEquals(false, offered.log(civic).offerDue())
        assertEquals(true, offered.log(corolla).offerDue())
    }

    @Test
    fun anEditReplacesTheEntryInPlaceAndADeleteRemovesOnlyThatEntry() {
        val logged = garage.logService(civic, oilInMarch).logService(civic, belt).logService(corolla, oilInMarch)
        val fixed = belt.copy(mileage = Miles(59_100))
        assertEquals(listOf(oilInMarch, fixed), logged.editService(civic, belt, fixed).log(civic).entries)
        assertEquals(listOf(belt), logged.deleteService(civic, oilInMarch).log(civic).entries)
        assertEquals(listOf(oilInMarch), logged.deleteService(civic, oilInMarch).log(corolla).entries)
    }

    @Test
    fun aSecondDeleteOfTheSameEntryRemovesNothingMore() {
        val logged = garage.logService(civic, oilInMarch).logService(civic, belt)
        val twice = logged.deleteService(civic, oilInMarch).deleteService(civic, oilInMarch)
        assertEquals(listOf(belt), twice.log(civic).entries)
    }

    @Test
    fun anEditOrADeleteAfterAnEarlierEntryWentChangesTheSameEntry() {
        val fixed = belt.copy(mileage = Miles(59_100))
        val moved = garage.logService(civic, oilInMarch).logService(civic, belt).logService(civic, tiresAboutTwoMonthsAgo).deleteService(civic, oilInMarch)
        assertEquals(listOf(fixed, tiresAboutTwoMonthsAgo), moved.editService(civic, belt, fixed).log(civic).entries)
        assertEquals(listOf(tiresAboutTwoMonthsAgo), moved.deleteService(civic, belt).log(civic).entries)
    }

    @Test
    fun anEditOrADeleteOfAnEntryLoggedTwiceChangesOneOfThem() {
        val fixed = belt.copy(mileage = Miles(59_100))
        val twice = garage.logService(civic, belt).logService(civic, oilInMarch).logService(civic, belt)
        assertEquals(listOf(fixed, oilInMarch, belt), twice.editService(civic, belt, fixed).log(civic).entries)
        assertEquals(listOf(oilInMarch, belt), twice.deleteService(civic, belt).log(civic).entries)
    }

    @Test
    fun anEntryKeepsItsNameWhenOthersComeAndGoAndLosesItWithAnEdit() {
        val logged = garage.logService(civic, oilInMarch).logService(civic, belt)
        val alone = logged.deleteService(civic, oilInMarch)
        assertEquals(belt, logged.log(civic).entryNamed(belt.entryName))
        assertEquals(belt, alone.log(civic).entryNamed(belt.entryName))
        assertEquals(null, alone.log(civic).entryNamed(oilInMarch.entryName))
        val fixed = belt.copy(mileage = Miles(59_100))
        val edited = alone.editService(civic, belt, fixed).log(civic)
        assertEquals(null, edited.entryNamed(belt.entryName))
        assertEquals(fixed, edited.entryNamed(fixed.entryName))
    }

    @Test
    fun anEntryReadBackFromItsFileKeepsItsName() {
        val told = tiresAboutTwoMonthsAgo.copy(done = DoneWhen.About(2, now + 1.nanoseconds))
        assertEquals(tiresAboutTwoMonthsAgo.entryName, told.entryName)
    }

    @Test
    fun anEntryCanBeReadBackFromItsName() {
        val detailed = belt.copy(details = EntryDetails(Money.ofCents(38_000), DoneBy.of("Sam's Garage"), EntryNote.of("Said \"soon\"")))
        listOf(oilInMarch, tiresAboutTwoMonthsAgo, belt, detailed).forEach { assertEquals(it, it.entryName.entry) }
        listOf("", "other", "{}", """{"item":"Unheard","source":"App","doneOn":"2026-03-20"}""").forEach { assertEquals(null, EntryName(it).entry) }
    }

    @Test
    fun anEditOfAnEntryThatIsGoneIsAddedOnce() {
        val fixed = oilInMarch.copy(mileage = Miles(1))
        val gone = garage.logService(civic, oilInMarch).logService(civic, belt).deleteService(civic, oilInMarch)
        val edited = gone.editService(civic, oilInMarch, fixed)
        assertEquals(listOf(belt, fixed), edited.log(civic).entries)
        assertEquals(edited, edited.editService(civic, oilInMarch, fixed))
    }

    @Test
    fun savingAnEntryThatIsGoneWithNoChangeDoesNotBringItBack() {
        val gone = garage.logService(civic, oilInMarch).logService(civic, belt).deleteService(civic, oilInMarch)
        assertEquals(gone, gone.editService(civic, oilInMarch, oilInMarch))
    }

    @Test
    fun aCarUsesTheDefaultIntervalsUntilTheUserSetsItsOwn() {
        val everyThreeThousand = checkNotNull(ServiceInterval.of(Miles(3_000), months = 3))
        val changed = garage.setIntervals(civic, mapOf(ServiceItem.OilChange to everyThreeThousand))
        assertEquals(ServiceIntervals.of(ServiceItem.OilChange), garage.log(civic).interval(ServiceItem.OilChange))
        assertEquals(everyThreeThousand, changed.log(civic).interval(ServiceItem.OilChange))
        assertEquals(ServiceIntervals.of(ServiceItem.BrakePads), changed.log(civic).interval(ServiceItem.BrakePads))
        assertEquals(ServiceIntervals.of(ServiceItem.OilChange), changed.log(corolla).interval(ServiceItem.OilChange))
    }

    @Test
    fun savingTheDefaultIntervalSavesOnlyTheServiceThatHadItsOwn() {
        val everyThreeThousand = checkNotNull(ServiceInterval.of(Miles(3_000), months = 3))
        val defaults = ServiceItem.entries.associateWith(ServiceIntervals::of)
        val reset = garage.setIntervals(civic, mapOf(ServiceItem.OilChange to everyThreeThousand)).setIntervals(civic, defaults)
        assertEquals(mapOf(ServiceItem.OilChange to ServiceIntervals.of(ServiceItem.OilChange)), reset.log(civic).intervals)
        assertEquals(MaintenanceLog(), garage.setIntervals(civic, defaults).log(civic))
    }
}
