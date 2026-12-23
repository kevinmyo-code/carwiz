package app.otto.graph

import app.otto.backend.PushRegistrations
import app.otto.backend.PushSent
import app.otto.backend.PushSignup
import app.otto.garage.Garage
import app.otto.garage.SavedCar
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.obd.DebugLog
import app.otto.voice.VehicleKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class PushSyncTest {
    private val sent = mutableListOf<PushSignup>()
    private val answers = ArrayDeque<PushSent>()
    private val server = object : PushRegistrations {
        override val timesInstallForgotten = MutableStateFlow(0)

        override suspend fun register(signup: PushSignup): PushSent {
            sent += signup
            return answers.removeFirstOrNull() ?: PushSent.Stored
        }
    }
    private val token = MutableStateFlow<String?>(null)
    private val garage = MutableStateFlow<Garage?>(Garage(listOf(car("f150", "Ford", "F-150", 2015), car("mystery", null, null, null))))
    private val recallAlerts = MutableStateFlow(true)

    private fun car(id: String, make: String?, model: String?, year: Int?) =
        SavedCar(CarId(id), id, vin = null, scans = emptyList(), told = CarDetails(make, model, year, engine = null, fuel = null))

    private fun TestScope.started() {
        backgroundScope.launch { PushSync(server, token, garage, recallAlerts, { "America/Chicago" }, DebugLog.Off, firstWait = 10.seconds).run() }
        runCurrent()
    }

    @Test
    fun nothingIsSentUntilThePhoneHasAPushToken() = runTest {
        started()
        assertEquals(emptyList(), sent)

        token.value = "fcm-1"
        runCurrent()

        assertEquals(listOf(PushSignup("fcm-1", "America/Chicago", true, listOf(VehicleKey("Ford", "F-150", 2015)))), sent)
    }

    @Test
    fun aNewTokenACarChangeOrTheSwitchSendsAgainButNothingElseDoes() = runTest {
        token.value = "fcm-1"
        started()

        garage.value = garage.value?.copy(introduced = true)
        runCurrent()
        token.value = "fcm-2"
        runCurrent()
        garage.value = Garage(listOf(car("outlander", "Mitsubishi", "Outlander", 2019)))
        runCurrent()
        recallAlerts.value = false
        runCurrent()

        assertEquals(
            listOf("fcm-1" to "F-150", "fcm-2" to "F-150", "fcm-2" to "Outlander", "fcm-2" to "Outlander"),
            sent.map { it.token to it.cars.single().model },
        )
        assertEquals(false, sent.last().recallAlerts)
    }

    @Test
    fun aNewInstallIsRegisteredWithTheSameCarsAndAFailureThereWaitsAsAnyOther() = runTest {
        token.value = "fcm-1"
        started()
        answers += PushSent.Failed("http_401")

        server.timesInstallForgotten.value = 1
        runCurrent()
        assertEquals(2, sent.size)
        server.timesInstallForgotten.value = 2
        runCurrent()
        assertEquals(2, sent.size)

        advanceTimeBy(10.seconds)
        runCurrent()
        assertEquals(listOf(sent.first()), sent.distinct())
        assertEquals(3, sent.size)
    }

    @Test
    fun aFailedSendRetriesWithAGrowingWaitAndARefusalStops() = runTest {
        answers += listOf(PushSent.Failed("http_503"), PushSent.Failed("http_503"))
        token.value = "fcm-1"
        started()

        advanceTimeBy(10.seconds)
        runCurrent()
        assertEquals(2, sent.size)
        advanceTimeBy(20.seconds)
        runCurrent()
        assertEquals(3, sent.size)

        answers += PushSent.Refused("http_400")
        token.value = "fcm-2"
        runCurrent()
        advanceTimeBy(1_000.seconds)
        assertEquals(4, sent.size)
    }
}
