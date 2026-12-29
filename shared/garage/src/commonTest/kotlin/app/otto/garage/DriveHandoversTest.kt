package app.otto.garage

import app.otto.model.CarDetails
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class DriveHandoversTest {
    private val mixedUpAt = Instant.parse("2026-12-20T10:00:00Z")
    private val givenBackAt = mixedUpAt + 2.days
    private val file = MemoryFile()
    private var phoneIsFull = false
    private val driveFiles = MemoryDriveFiles().let { kept ->
        object : DriveFiles by kept {
            override suspend fun write(name: String, text: String) = if (phoneIsFull) error("no space left") else kept.write(name, text)
        }
    }
    private val book = DriveBook(driveFiles)

    private fun openedGarage() = SavedGarage(GarageStore(file, KeptCopies()), now = { givenBackAt })

    private suspend fun TestScope.appStartsAgain() = openedGarage().also {
        carWatch(DongleRadio(), it, driveFiles = driveFiles)
        it.load()
        runCurrent()
    }

    private suspend fun drove(started: Instant) = book.save(RecordedDrive(moose, started, started + 20.minutes, emptyMap(), emptyList()))

    private suspend fun theAppStopsRightAfterTheTruckGotItsVinBack() {
        val garage = openedGarage()
        garage.update {
            it.add(moose, "Moose", civicVin, listOf(Scan(mixedUpAt, carScan(civicVin))))
                .tell(moose, CarDetails("Jeep", "Cherokee", 1998, engine = null, fuel = null))
                .decoded(moose, civicVin, VinDecode.Decoded(CarDetails("Ford", "F-150", 2016, engine = null, fuel = null), emptySet()))
                .add(truck, "Truck")
        }
        garage.update { it.typeVin(truck, civicVin.value) }
    }

    @Test
    fun theDrivesMoveAfterARestartWhenTheAppStoppedBeforeTheyMoved() = runTest {
        drove(mixedUpAt - 5.hours)
        drove(mixedUpAt + 1.hours)
        theAppStopsRightAfterTheTruckGotItsVinBack()
        appStartsAgain()
        assertEquals(listOf(mixedUpAt - 5.hours), book.startTimes(moose))
        assertEquals(listOf(mixedUpAt + 1.hours), book.startTimes(truck))
    }

    @Test
    fun aDriveFromAfterTheMoveStaysOnItsOwnCarAlsoAfterAnotherRestart() = runTest {
        drove(mixedUpAt + 1.hours)
        theAppStopsRightAfterTheTruckGotItsVinBack()
        drove(givenBackAt + 1.hours)
        appStartsAgain()
        assertEquals(listOf(givenBackAt + 1.hours), book.startTimes(moose))
        assertEquals(emptyList(), openedGarage().load().handovers)
    }

    @Test
    fun theDrivesMoveOnceAFullPhoneHasRoomAgain() = runTest {
        drove(mixedUpAt + 1.hours)
        theAppStopsRightAfterTheTruckGotItsVinBack()
        phoneIsFull = true
        val garage = appStartsAgain()
        assertEquals(listOf(mixedUpAt + 1.hours), book.startTimes(moose))
        phoneIsFull = false
        garage.update { it.rename(truck, "F-150") }
        runCurrent()
        assertEquals(emptyList(), book.startTimes(moose))
        assertEquals(listOf(mixedUpAt + 1.hours), book.startTimes(truck))
    }
}
