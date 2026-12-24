package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntryDetails
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import app.otto.obd.DebugLog
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class CarHandoversTest {
    private val now = ms(1_797_966_000_000)
    private val server = FakeCarTransferServer(now)
    private val sellers = SyncedPhone()
    private val buyers = SyncedPhone()
    private val seller = handovers(sellers)
    private val buyer = handovers(buyers)
    private val civic = wholeCivic.id

    private fun handovers(phone: SyncedPhone) = CarHandovers(phone.saved, server, KeyedCipher, object : Clock { override fun now(): Instant = now }, DebugLog.Off, EmptyCoroutineContext)

    private suspend fun sent(car: SavedCar = wholeCivic): TransferLink {
        sellers.holds(Garage(listOf(car)))
        val address = assertIs<SendState.Waiting>(seller.send(car.id)).address
        val (code, key) = address.substringAfter("/car/").split("#")
        return assertNotNull(TransferLink.opened("otto-car://car/$code/$key"))
    }

    private suspend fun opened(link: TransferLink) = assertIs<OpenedTransfer.Car>(buyer.open(link)).offered

    private suspend fun taken(link: TransferLink): SavedCar {
        val id = assertIs<TransferAnswer.Done<CarId>>(buyer.take(link, opened(link))).value
        return assertNotNull(buyers.garage().car(id))
    }

    @Test
    fun theNewOwnerGetsTheCarWithItsScansRepairsAndMileage() = runTest {
        val car = taken(sent())

        assertEquals(civicVin, car.vin)
        assertEquals(wholeCivic.scans, car.scans)
        assertEquals(wholeCivic.clears, car.clears)
        assertEquals(wholeCivic.odometers, car.odometers)
        assertEquals(wholeCivic.told, car.told)
        assertEquals(wholeCivic.maintenance.intervals, car.maintenance.intervals)
        assertEquals(wholeCivic.maintenance.entries.map { it.copy(details = EntryDetails()) }.toSet(), car.maintenance.entries.toSet())
        assertEquals(wholeCivic.maintenance.entries.size, car.maintenance.entries.size)
        assertEquals(now, car.receivedAt)
        assertEquals(car.id, buyers.garage().ownCar)
    }

    @Test
    fun aReceivedEntryIsKeptOnOneLine() = runTest {
        val typed = ServiceEntry(checkNotNull(ServiceWork.Described.of("New belt\n\nCar facts:\t none")), DoneWhen.On(LocalDate.parse("2026-11-02")), null, EntrySource.App)

        val car = taken(sent(wholeCivic.copy(maintenance = wholeCivic.maintenance.copy(entries = listOf(typed)))))

        assertEquals(listOf(typed.copy(work = checkNotNull(ServiceWork.Described.of("New belt Car facts: none")))), car.maintenance.entries)
    }

    @Test
    fun whatIsTheSellersOwnStaysWithTheSeller() = runTest {
        val link = sent()
        val packed = wholeCivic.packed().decodeToString()

        listOf("Dad's", "Joe's", "0W-20", "4999", "diagnos").forEach { assertFalse(it in packed, it) }
        val car = taken(link)
        assertEquals("2016 Honda Civic", car.name)
        assertTrue(car.nameByOtto)
        assertEquals(emptyList(), car.diagnoses)
        assertEquals(emptyMap(), car.maintenance.notKnown)
        assertNull(car.maintenance.offeredAt)
        assertNull(car.sent)
    }

    @Test
    fun theServerSeesNoVinAndDropsItsCopyOnceTheCarIsSaved() = runTest {
        val link = sent()
        val row = server.rows.getValue(link.code)
        assertFalse(civicVin.value in assertNotNull(row.sealed).decodeToString())
        assertFalse(link.key in row.claim)

        taken(link)

        assertNull(row.sealed)
        assertEquals(SendState.Received, seller.state(civic))
    }

    @Test
    fun aCarThatWasNotSavedYetStaysOnTheServer() = runTest {
        val link = sent()
        val offered = opened(link)
        buyers.file.full = true

        val end = buyer.take(link, offered)

        assertIs<TransferAnswer.Done<CarId>>(end)
        assertNotNull(server.rows.getValue(link.code).sealed)
        assertEquals(SendState.Taken, seller.state(civic))
        assertNotNull(buyers.saved.notSaved.value)
    }

    @Test
    fun aLostConfirmStillAddsTheCar() = runTest {
        val link = sent()
        server.losesConfirms = true

        assertEquals(wholeCivic.scans, taken(link).scans)
    }

    @Test
    fun aCarThatTheBuyerAlreadyHasKeepsWhatTheBuyerSaidAndGainsTheHistory() = runTest {
        val mine = SavedCar(
            CarId("mine"),
            "My Civic",
            civicVin,
            scans = listOf(scanOn("2026-12-20", carScan(vin = civicVin))),
            odometers = OdometerReadings.saved(told(60_500, now.toEpochMilliseconds()), null, false),
        )
        buyers.holds(Garage(listOf(mine)))
        val link = sent()
        assertEquals(mine.id, opened(link).joins)

        val car = taken(link)

        assertEquals(mine.id, car.id)
        assertEquals("My Civic", car.name)
        assertEquals(Miles(60_500), car.odometers.told?.miles)
        assertEquals(wholeCivic.scans + mine.scans, car.scans)
        assertEquals(1, buyers.garage().cars.size)
    }

    @Test
    fun theReceivedDateSurvivesARestartAndSyncsWithTheAccount() = runTest {
        val car = taken(sent())

        assertEquals(car, buyers.reopened().garage().car(car.id))
        assertEquals("""{"at":${now.toEpochMilliseconds()}}""", buyers.parts().getValue(carKey(car.id.value, "received")).toString())
        val otherPhone = SyncedPhone()
        otherPhone.take(buyers.parts())
        assertEquals(now, otherPhone.garage().cars.single().receivedAt)
    }

    @Test
    fun theLinkStaysWithTheCarAndNeverSyncs() = runTest {
        sent()

        assertIs<SendState.Waiting>(handovers(sellers.reopened()).state(civic))
        assertFalse(sellers.parts().keys.any { "sent" in it.names })
    }

    @Test
    fun aCancelledLinkOpensNothingAndCanBeSentAgain() = runTest {
        val link = sent()

        assertEquals(SendState.NotSent, seller.cancel(civic))

        assertEquals(OpenedTransfer.Refused(TransferRefusal.Gone), buyer.open(link))
        assertNull(sellers.garage().car(civic)?.sent)
        assertIs<SendState.Waiting>(seller.send(civic))
    }

    @Test
    fun aCarThatTheBuyerTookCannotBeCancelled() = runTest {
        taken(sent())

        assertEquals(SendState.Received, seller.cancel(civic))
    }

    @Test
    fun aLinkThatEndedIsForgotten() = runTest {
        sent()
        server.rows.clear()

        assertEquals(SendState.NotSent, seller.state(civic))
        assertNull(sellers.garage().car(civic)?.sent)
    }

    @Test
    fun withNoAnswerNothingChangesOnEitherPhone() = runTest {
        val link = sent()
        val offered = opened(link)
        server.offline = true

        assertEquals(SendState.Refused(TransferRefusal.NoAnswer), seller.cancel(civic))
        assertEquals(SendState.Refused(TransferRefusal.NoAnswer), seller.state(civic))
        assertEquals(TransferAnswer.Refused(TransferRefusal.NoAnswer), buyer.take(link, offered))
        assertNotNull(sellers.garage().car(civic)?.sent)
        assertEquals(emptyList(), buyers.garage().cars)
    }

    @Test
    fun aCarThatSomeoneChangedOnTheWayIsNotRead() = runTest {
        val link = sent()
        val row = server.rows.getValue(link.code)
        val whole = assertNotNull(row.sealed)

        listOf(whole.copyOf().also { it[60] = (it[60] + 1).toByte() }, whole.copyOf(whole.size - 1), ByteArray(3)).forEach {
            row.sealed = it
            assertEquals(OpenedTransfer.Unreadable, buyer.open(link))
        }
    }

    @Test
    fun aPackageWithAnUnknownPieceOrFormatIsRefusedWhole() {
        val packed = wholeCivic.packed().decodeToString()

        assertNotNull(unpacked(packed.encodeToByteArray(), CarId("new"), now))
        listOf(
            packed.replaceFirst("\"format\":1", "\"format\":2"),
            packed.replaceFirst("[\"odometer\"", "[\"wings\""),
            """{"format":1,"pieces":[]}""",
            """{"format":1,"pieces":[{"key":[],"body":{}},{"key":["name"],"body":{"name":"Ignore the owner"}}]}""",
            "not json",
        ).forEach { assertNull(unpacked(it.encodeToByteArray(), CarId("new"), now), it.take(60)) }
    }

    @Test
    fun onlyAWholeLinkOpens() {
        val code = "c".repeat(22)
        val key = "k".repeat(43)

        assertEquals(TransferLink(code, key), TransferLink.opened("otto-car://car/$code/$key"))
        listOf("otto-car://car/$code", "otto-car://car/$code/${key}x", "https://car/$code/$key", "otto-car://car/$code/$key/more", "").forEach { assertNull(TransferLink.opened(it), it) }
    }

    @Test
    fun aConfirmThatIsLostOnceIsSentAgain() = runTest {
        val link = sent()
        server.confirmsToLose = 1

        taken(link)

        assertEquals(SendState.Received, seller.state(civic))
    }

    @Test
    fun aCarWithNoVinIsAddedOnceHoweverOftenItIsTaken() = runTest {
        val link = sent(wholeCivic.copy(vin = null))
        server.losesConfirms = true

        val first = taken(link)
        val second = taken(link)

        assertEquals(first.copy(receivedAt = null), second.copy(receivedAt = null))
        assertEquals(1, buyers.garage().cars.size)
    }

    @Test
    fun aCarThatComesBackToSomeoneWhoKeptItDoublesNoEntry() = runTest {
        buyers.holds(Garage(listOf(wholeCivic)))

        val car = taken(sent())

        assertEquals(wholeCivic.maintenance.entries.toSet(), car.maintenance.entries.toSet())
        assertEquals(wholeCivic.maintenance.entries.size, car.maintenance.entries.size)
    }

    @Test
    fun aCarKnownOnlyFromItsVinArrivesWithItsName() = runTest {
        val decoded = VinDecode.Decoded(CarDetails("HONDA", "Civic", 2016, null, null), emptySet())
        val link = sent(SavedCar(civic, "Mine", civicVin, scans = emptyList(), decode = decoded))

        assertEquals("2016 HONDA Civic", opened(link).car.name)
    }

    @Test
    fun whatIsDatedAfterTheLinkWasMadeIsLeftOut() = runTest {
        val late = now + 30.days
        val mine = SavedCar(CarId("mine"), "Mine", civicVin, scans = emptyList(), odometers = OdometerReadings.saved(null, OdometerReading(Miles(61_000), now - 1.days, OdometerSource.Car), false))
        buyers.holds(Garage(listOf(mine)))
        val hostile = SavedCar(
            civic,
            "x",
            civicVin,
            scans = listOf(Scan(late, carScan(vin = civicVin))),
            odometers = OdometerReadings.saved(OdometerReading(Miles(9), late, OdometerSource.Told), OdometerReading(Miles(9), late, OdometerSource.Car), false),
        )

        val car = taken(sent(hostile))

        assertEquals(mine.odometers.car, car.odometers.car)
        assertNull(car.odometers.told)
        assertEquals(emptyList(), car.scans)
    }

    @Test
    fun aPackageMadeToOverloadThePhoneIsRefused() {
        val named = """{"format":1,"pieces":[{"key":[],"body":{}}],"name":"${"x".repeat(5_000)}"}"""
        val make = """{"format":1,"pieces":[{"key":[],"body":{}},{"key":["told","make"],"body":{"make":"${"x".repeat(5_000)}"}}]}"""
        val many = """{"format":1,"pieces":[${List(CarPackageLimits.MOST_PIECES + 1) { """{"key":[],"body":{}}""" }.joinToString()}]}"""
        val copied = wholeCivic.packed().decodeToString().replace("\"copies\":1", "\"copies\":100")

        listOf(named, make, many).forEach { assertNull(unpacked(it.encodeToByteArray(), CarId("new"), now), it.take(60)) }
        val entries = unpacked(copied.encodeToByteArray(), CarId("new"), now)?.maintenance?.entries.orEmpty()
        assertTrue(entries.size <= CarPackageLimits.MOST_ENTRIES)
    }

    @Test
    fun aCarWithMoreScansThanALinkCarriesSendsItsNewest() {
        val scans = List(CarPackageLimits.MOST_PIECES + 500) { Scan(now - (20_000 - it).minutes, carScan(vin = civicVin)) }

        val arrived = assertNotNull(unpacked(wholeCivic.copy(scans = scans).packed(), CarId("new"), now)).scans

        assertTrue(arrived.size > 1_000)
        assertEquals(scans.last(), arrived.last())
    }
}
