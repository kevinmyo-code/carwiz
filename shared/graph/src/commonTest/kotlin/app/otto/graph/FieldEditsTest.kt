package app.otto.graph

import app.otto.garage.ClearEnd
import app.otto.garage.CodeClear
import app.otto.garage.DiagnosisState
import app.otto.garage.FilingTarget
import app.otto.garage.Fix
import app.otto.garage.FixFor
import app.otto.garage.FixSource
import app.otto.garage.Garage
import app.otto.garage.Received
import app.otto.garage.SavedCar
import app.otto.garage.Scan
import app.otto.garage.VinDecode
import app.otto.garage.cleared
import app.otto.garage.deleteService
import app.otto.garage.diagnosed
import app.otto.garage.editService
import app.otto.garage.fixed
import app.otto.garage.fixedBy
import app.otto.garage.logService
import app.otto.garage.openCodedDiagnoses
import app.otto.garage.repairAnswered
import app.otto.garage.repairAsked
import app.otto.garage.repairToAsk
import app.otto.garage.serviceNotKnown
import app.otto.garage.setIntervals
import app.otto.model.AnsweredBy
import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.DoneWhen
import app.otto.model.DriverAnswer
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.ServiceInterval
import app.otto.model.ServiceIntervals
import app.otto.model.ServiceItem
import app.otto.model.Vin
import app.otto.obd.CarScan
import app.otto.obd.DtcCode
import app.otto.obd.Readiness
import app.otto.obd.Reading
import app.otto.sync.SyncState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class FieldEditsTest {
    private val cloud = Cloud()

    private suspend fun SyncedPhone.gti(): SavedCar = assertNotNull(garage().car(gti))

    private suspend fun TestScope.afterBothPhonesEdit(before: (Garage) -> Garage, atHome: (Garage) -> Garage, aDayLaterInTheCar: (Garage) -> Garage): SavedCar {
        val inCar = SyncedPhone(this, cloud)
        inCar.change { before(it.add(gti, "GTI")) }
        inCar.signIn()
        val home = SyncedPhone(this, cloud)
        home.signIn()
        assertEquals(inCar.gti().withoutOwnMarks(), home.gti().withoutOwnMarks())
        inCar.appShown.value = false
        runCurrent()

        home.change(atHome)
        advanceTimeBy(24.hours)
        inCar.change(aDayLaterInTheCar)
        repeat(2) {
            listOf(inCar, home).forEach { phone ->
                phone.opensTheApp()
                assertEquals(SyncState.InStep, phone.sync.state.value)
            }
        }
        assertEquals(inCar.gti().withoutOwnMarks(), home.gti().withoutOwnMarks())
        return home.gti()
    }

    @Test
    fun aRenameOutlivesAVinThatTheOtherPhoneReads() = runTest {
        val car = afterBothPhonesEdit(
            before = { it },
            atHome = { it.rename(gti, "Track car") },
            aDayLaterInTheCar = { assertIs<Received.Saved>(it.receive(scanOf(vin), FilingTarget.UserPicked(gti))).garage },
        )
        assertEquals("Track car" to vin, car.name to car.vin)
    }

    @Test
    fun anIntervalOutlivesAnotherIntervalSetOnTheOtherPhone() = runTest {
        val car = afterBothPhonesEdit(
            before = { it.setIntervals(gti, mapOf(ServiceItem.OilChange to every(10_000))) },
            atHome = { it.setIntervals(gti, mapOf(ServiceItem.OilChange to every(7_500))) },
            aDayLaterInTheCar = { it.setIntervals(gti, mapOf(ServiceItem.BrakePads to every(40_000))) },
        )
        assertEquals(mapOf(ServiceItem.OilChange to every(7_500), ServiceItem.BrakePads to every(40_000)), car.maintenance.intervals)
    }

    @Test
    fun aLoggedFixOutlivesANewDiagnosisOfTheSameCodeOnTheOtherPhone() = runTest {
        val oilChangeDay = Instant.parse("2026-09-21T00:00:00Z")
        val fix = Fix(FixSource.Logged(oilChange, oilChangeDay), RepairKind.VacuumLeak)
        val car = afterBothPhonesEdit(
            before = { it.diagnosed(gti, now - 30.days, setOf(lean), fixesForLean) },
            atHome = { it.diagnosed(gti, now - 2.days, setOf(lean), fixesForLean) },
            aDayLaterInTheCar = { it.logService(gti, oilChange).fixedBy(gti, oilChange, FixFor(lean, RepairKind.VacuumLeak), now, TimeZone.UTC) },
        )
        assertEquals(listOf(now - 30.days to DiagnosisState.Fixed(fix), now - 2.days to DiagnosisState.Open), car.diagnoses.map { it.call to it.state })
    }

    @Test
    fun aCallOnEachPhoneAboutTheSameCodeLeavesTheLaterDiagnosisForOneFixToClose() = runTest {
        val car = afterBothPhonesEdit(
            before = { it },
            atHome = { it.diagnosed(gti, now - 2.days, setOf(lean), fixesForLean) },
            aDayLaterInTheCar = { it.diagnosed(gti, now - 1.days, setOf(lean), fixesForLean) },
        )
        assertEquals(listOf(now - 1.days), car.openCodedDiagnoses.map { it.call })
    }

    @Test
    fun aServiceTheUserStillDoesNotRememberOutlivesTheEntryDeletedOnTheOtherPhone() = runTest {
        val car = afterBothPhonesEdit(
            before = { it.serviceNotKnown(gti, ServiceItem.OilChange, now - 9.days) },
            atHome = { it.logService(gti, oilChange).deleteService(gti, oilChange) },
            aDayLaterInTheCar = { it.serviceNotKnown(gti, ServiceItem.OilChange, now) },
        )
        assertEquals(mapOf(ServiceItem.OilChange to now), car.maintenance.notKnown)
    }

    @Test
    fun anOdometerTheUserStillDoesNotKnowOutlivesAnOlderReadingOnTheOtherPhone() = runTest {
        val car = afterBothPhonesEdit(
            before = { it.notKnown(gti, setOf(CriticalDetail.Odometer), now - 9.days) },
            atHome = { it.readOdometer(gti, reading.copy(at = now - 1.days)) },
            aDayLaterInTheCar = { it.notKnown(gti, setOf(CriticalDetail.Odometer), now) },
        )
        assertEquals(mapOf(CriticalDetail.Odometer to now), car.notKnown)
    }

    @Test
    fun anIntervalSetBackToTheDefaultStaysThereWhenTheOtherPhoneSetsAnother() = runTest {
        val car = afterBothPhonesEdit(
            before = { it.setIntervals(gti, mapOf(ServiceItem.OilChange to every(10_000))) },
            atHome = { it.setIntervals(gti, mapOf(ServiceItem.OilChange to ServiceIntervals.of(ServiceItem.OilChange))) },
            aDayLaterInTheCar = { it.setIntervals(gti, mapOf(ServiceItem.BrakePads to every(40_000))) },
        )
        assertEquals(ServiceIntervals.of(ServiceItem.OilChange), car.maintenance.interval(ServiceItem.OilChange))
        assertEquals(every(40_000), car.maintenance.interval(ServiceItem.BrakePads))
    }

    @Test
    fun anIntervalSetAfterTheOtherPhoneWentBackToTheDefaultHolds() = runTest {
        val car = afterBothPhonesEdit(
            before = { it.setIntervals(gti, mapOf(ServiceItem.OilChange to every(10_000))) },
            atHome = { it.setIntervals(gti, mapOf(ServiceItem.OilChange to ServiceIntervals.of(ServiceItem.OilChange))) },
            aDayLaterInTheCar = { it.setIntervals(gti, mapOf(ServiceItem.OilChange to every(7_500))) },
        )
        assertEquals(every(7_500), car.maintenance.interval(ServiceItem.OilChange))
    }

    @Test
    fun anIntervalSetBackToTheDefaultWhileSignedOutStaysThereAfterTheNextSignIn() = runTest {
        val phone = SyncedPhone(this, cloud)
        phone.change { it.add(gti, "GTI").setIntervals(gti, mapOf(ServiceItem.OilChange to every(10_000))) }
        phone.signIn()
        phone.signOut()
        phone.change { it.setIntervals(gti, mapOf(ServiceItem.OilChange to ServiceIntervals.of(ServiceItem.OilChange))) }
        phone.signIn()
        assertEquals(SyncState.InStep, phone.sync.state.value)
        assertEquals(ServiceIntervals.of(ServiceItem.OilChange), phone.gti().maintenance.interval(ServiceItem.OilChange))
    }

    @Test
    fun anIntervalOutlivesAServiceTheUserDoesNotRememberOnTheOtherPhone() = runTest {
        val car = afterBothPhonesEdit(
            before = { it.setIntervals(gti, mapOf(ServiceItem.OilChange to every(10_000))) },
            atHome = { it.setIntervals(gti, mapOf(ServiceItem.OilChange to every(7_500))) },
            aDayLaterInTheCar = { it.serviceNotKnown(gti, ServiceItem.TireRotation, now) },
        )
        assertEquals(mapOf(ServiceItem.OilChange to every(7_500)), car.maintenance.intervals)
        assertEquals(mapOf(ServiceItem.TireRotation to now), car.maintenance.notKnown)
    }

    @Test
    fun aCorrectedDetailOutlivesAnOdometerReadOnTheOtherPhone() = runTest {
        val car = afterBothPhonesEdit(
            before = { it.tell(gti, golf).notKnown(gti, setOf(CriticalDetail.Odometer), now) },
            atHome = { it.tell(gti, golf.copy(model = "GTI")) },
            aDayLaterInTheCar = { it.readOdometer(gti, reading) },
        )
        assertEquals(golf.copy(model = "GTI") to reading, car.told to car.odometers.car)
        assertEquals(emptyMap(), car.notKnown)
    }

    @Test
    fun aNotKnownMarkThatTheOtherPhonesReadingAnswersGoesFromBothPhones() = runTest {
        val car = afterBothPhonesEdit(
            before = { it.readOdometer(gti, reading) },
            atHome = { it.notKnown(gti, setOf(CriticalDetail.Odometer), reading.at - 1.minutes) },
            aDayLaterInTheCar = { it },
        )
        assertEquals(emptyMap(), car.notKnown)
        assertEquals(reading, car.odometers.car)
    }

    @Test
    fun aDetailToldOnOnePhoneOutlivesAnOdometerReadOnTheOther() = runTest {
        val car = afterBothPhonesEdit(
            before = { it.notKnown(gti, setOf(CriticalDetail.Odometer), now) },
            atHome = { it.tell(gti, golf) },
            aDayLaterInTheCar = { it.readOdometer(gti, reading) },
        )
        assertEquals(golf to reading, car.told to car.odometers.car)
    }

    @Test
    fun aCorrectedMileageStaysCorrectedWhenTheOtherPhoneReadTheCarMeanwhile() = runTest {
        val typo = oilChange.copy(done = DoneWhen.On(now.toLocalDateTime(TimeZone.UTC).date), mileage = Miles(65_100))
        val laterReading = OdometerReading(Miles(61_520), now + 1.hours, OdometerSource.Car)
        val car = afterBothPhonesEdit(
            before = { it.readOdometer(gti, OdometerReading(Miles(61_000), now - 20.days, OdometerSource.Car)).logService(gti, typo) },
            atHome = { it.editService(gti, typo, typo.copy(mileage = Miles(61_500))) },
            aDayLaterInTheCar = { it.readOdometer(gti, laterReading) },
        )
        assertEquals(Miles(61_500) to laterReading, car.odometers.told?.miles to car.odometers.car)
        assertEquals(null, car.odometers.conflict)
    }

    @Test
    fun aRepairThatDidNotHoldStaysSoWhenTheOtherPhoneOnlySawTheCodeGone() = runTest {
        val repair = oilChange.copy(done = DoneWhen.On((now - 40.days).toLocalDateTime(TimeZone.UTC).date))
        val car = afterBothPhonesEdit(
            before = {
                it.diagnosed(gti, now - 41.days, setOf(lean), fixesForLean).logService(gti, repair)
                    .fixedBy(gti, repair, FixFor(lean, RepairKind.VacuumLeak), now, TimeZone.UTC).cleared(gti, CodeClear(now - 38.days, listOf(lean), ClearEnd.Cleared, null))
            },
            atHome = { it.scanned(gti, now - 10.days, listOf(lean)) },
            aDayLaterInTheCar = { it.scanned(gti, now - 1.days, emptyList()) },
        )
        assertEquals(now - 10.days, assertIs<DiagnosisState.Failed>(car.diagnoses.single().state).at)
    }

    @Test
    fun whatTheDriverAnsweredOnOnePhoneOutlivesTheQuestionAskedOnTheOther() = runTest {
        val repair = oilChange.copy(done = DoneWhen.On((now - 4.days).toLocalDateTime(TimeZone.UTC).date))
        val answer = DriverAnswer(RepairWorked.NotSure, now - 1.days, AnsweredBy.Tap)
        val car = afterBothPhonesEdit(
            before = { it.diagnosed(gti, now - 5.days, setOf(lean), fixesForLean).logService(gti, repair).fixedBy(gti, repair, FixFor(lean, RepairKind.VacuumLeak), now, TimeZone.UTC) },
            atHome = { it.repairAnswered(gti, now - 5.days, RepairKind.VacuumLeak, answer) },
            aDayLaterInTheCar = { it.repairAsked(gti, now - 5.days, now - 2.days) },
        )
        val fixed = assertIs<DiagnosisState.Fixed>(car.diagnoses.single().state)
        assertEquals(answer to listOf(now - 2.days), fixed.answer to fixed.asks)
        assertEquals(null, car.repairToAsk(now))
    }

    @Test
    fun aTypedNameOutlivesAVinDecodeOnTheOtherPhone() = runTest {
        val decoded = VinDecode.Decoded(golf, emptySet())
        val car = afterBothPhonesEdit(
            before = { it.delete(gti).add(gti, "New car", vin) },
            atHome = { it.rename(gti, "Track car") },
            aDayLaterInTheCar = { it.decoded(gti, vin, decoded).also { named -> assertEquals("2017 Volkswagen Golf", named.car(gti)?.name) } },
        )
        assertEquals("Track car", car.name)
    }

    @Test
    fun theSameEntryLoggedHereAndDeletedThereLeavesOneLogbook() = runTest {
        val car = afterBothPhonesEdit(
            before = { it.logService(gti, oilChange) },
            atHome = { it.logService(gti, oilChange) },
            aDayLaterInTheCar = { it.deleteService(gti, oilChange) },
        )
        assertEquals(emptyList(), car.maintenance.entries)
    }

    @Test
    fun oneOfTwoEqualEntriesDeletedOnBothPhonesLeavesOne() = runTest {
        val car = afterBothPhonesEdit(
            before = { it.logService(gti, oilChange).logService(gti, oilChange) },
            atHome = { it.deleteService(gti, oilChange) },
            aDayLaterInTheCar = { it.deleteService(gti, oilChange) },
        )
        assertEquals(listOf(oilChange), car.maintenance.entries)
    }

    @Test
    fun oneMoreEqualEntryLoggedOnBothPhonesIsOneMore() = runTest {
        val car = afterBothPhonesEdit(
            before = { it.logService(gti, oilChange) },
            atHome = { it.logService(gti, oilChange) },
            aDayLaterInTheCar = { it.logService(gti, oilChange) },
        )
        assertEquals(listOf(oilChange, oilChange), car.maintenance.entries)
    }

    private companion object {
        val vin = assertNotNull(Vin.parse("WVWZZZ1KZAW000001"))
        val lean = assertNotNull(DtcCode.parse("P0171"))
        val fixesForLean = listOf(RepairKind.VacuumLeak)
        val golf = CarDetails("Volkswagen", "Golf", 2017, null, null)
        val reading = OdometerReading(Miles(61_500), now, OdometerSource.Car)

        fun every(miles: Int) = assertNotNull(ServiceInterval.of(Miles(miles), 12))

        fun scanOf(vin: Vin) = Scan(
            now,
            CarScan(Reading.Read(vin), Reading.Read(emptyList()), Reading.Read(emptyList()), Reading.Read(emptyList()), Reading.Read(Readiness(false, 0, emptyMap())), Reading.NotRead.NoData),
        )
    }
}
