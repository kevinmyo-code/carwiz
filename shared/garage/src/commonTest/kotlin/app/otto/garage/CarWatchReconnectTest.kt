package app.otto.garage

import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CarWatchReconnectTest {
    private val dongle = NearbyAdapter("00:11", "OBDII")
    private val civic = CarId("civic")
    private val radio = FakeRadio().apply { replies = healthyCar + vinReply(civicVin) + ("03" to "43010301") }
    private val garage = SavedGarage(GarageStore(MemoryFile(), KeptCopies()))
    private val holdFile = MemoryFile()
    private val driveFiles = MemoryDriveFiles()
    private val appShown = MutableStateFlow(false)
    private val callUp = MutableStateFlow(false)

    private suspend fun TestScope.watch(): CarWatch {
        garage.update { it.add(civic, "Civic", civicVin) }
        val start = testScheduler.timeSource.markNow()
        return CarWatch(
            backgroundScope,
            radio,
            garage,
            SavedHold(holdFile),
            foreground = MutableStateFlow(true),
            appShown = appShown,
            callUp = callUp,
            now = { at(1_000) + start.elapsedNow() },
            time = testScheduler.timeSource,
            newId = { CarId("new") },
            decoder = vinNeverDecodes,
            drives = DriveBook(driveFiles),
        )
    }

    private suspend fun TestScope.parkedForSixMinutes(): CarWatch {
        val watch = watch()
        watch.scanning.read(dongle, target = null)
        adapterLosesPower()
        delay(6.minutes)
        assertIs<LinkState.Reconnecting>(watch.state.value)
        return watch
    }

    private fun adapterLosesPower() {
        radio.refuse = ScanProblem.CouldNotConnect
        radio.connectTakes = 12.seconds
        radio.links.last().drop()
    }

    private fun keyGoesOn() {
        radio.refuse = null
        radio.connectTakes = 1.seconds
    }

    private suspend fun TestScope.connectsWithin(watch: CarWatch, wait: Duration): Boolean {
        delay(wait)
        return watch.state.value == LinkState.Connected(dongle)
    }

    @Test
    fun openingTheAppBeforeTheKeyGoesOnConnectsSoonAfterTheKey() = runTest {
        val watch = parkedForSixMinutes()
        appShown.value = true
        delay(20.seconds)
        keyGoesOn()
        assertTrue(connectsWithin(watch, 20.seconds), "${watch.state.value}")
    }

    @Test
    fun aCallThatStartsWithTheAppOpenConnectsSoonAfterTheKey() = runTest {
        appShown.value = true
        val watch = parkedForSixMinutes()
        callUp.value = true
        delay(20.seconds)
        keyGoesOn()
        assertTrue(connectsWithin(watch, 20.seconds), "${watch.state.value}")
    }

    @Test
    fun aSearchThatSeesTheHeldDongleConnectsItAtOnce() = runTest {
        appShown.value = true
        val watch = parkedForSixMinutes()
        keyGoesOn()
        radio.sightings = flow {
            while (true) {
                emit(dongle)
                delay(1.seconds)
            }
        }
        backgroundScope.launch { watch.scanning.search(target = null) }
        assertTrue(connectsWithin(watch, 3.seconds), "${watch.state.value}")
    }

    @Test
    fun scanNowWhileTheLinkWaitsConnectsAndReadsTheCar() = runTest {
        appShown.value = true
        val watch = parkedForSixMinutes()
        keyGoesOn()
        val asked = async { watch.scanNow(civic) }
        delay(3.seconds)
        assertTrue(asked.isCompleted, "scan now still waits")
        assertEquals(ScanNow.Filed(civic), asked.await())
    }

    @Test
    fun scanNowWithTheDongleOutOfReachSaysThatNoAdapterIsConnected() = runTest {
        appShown.value = true
        val watch = parkedForSixMinutes()
        val asked = async { watch.scanNow(civic) }
        delay(13.seconds)
        assertTrue(asked.isCompleted, "scan now still waits")
        assertEquals(ScanNow.NoAdapter, asked.await())
    }

    @Test
    fun ottoStartedInTheCarScansItAsSoonAsItConnects() = runTest {
        SavedHold(holdFile).write(dongle)
        val watch = watch()
        delay(1.seconds)
        assertEquals(LinkState.Connected(dongle), watch.state.value)
        assertEquals(1, garage.load().car(civic)?.scans?.size)
    }

    @Test
    fun aFourMinuteDriveRightAfterARestartIsSaved() = runTest {
        radio.replies += mapOf("0100" to "4100BFBFA813", "0105" to "41057B", "010D" to "410D3C")
        SavedHold(holdFile).write(dongle)
        watch()
        delay(4.minutes)
        adapterLosesPower()
        delay(20.minutes)
        assertEquals(1, driveFiles.texts.size)
    }
}
