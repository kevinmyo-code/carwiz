package app.otto.graph

import app.otto.backend.AccountLink
import app.otto.backend.BackendAccountServer
import app.otto.backend.BackendPushRegistrations
import app.otto.backend.BearerCalls
import app.otto.backend.Http
import app.otto.backend.HttpAnswer
import app.otto.backend.HttpMethod
import app.otto.backend.HttpRequest
import app.otto.backend.InstallToken
import app.otto.backend.Platform
import app.otto.backend.ProviderToken
import app.otto.garage.Garage
import app.otto.garage.SavedCar
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.obd.DebugLog
import app.otto.voice.VoiceLog
import app.otto.voice.demo.NoNameBook
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class PushAfterAccountDeletionTest {
    private val server = InstallServer()
    private val garage = Garage(listOf(SavedCar(CarId("f150"), "f150", vin = null, scans = emptyList(), told = CarDetails("Ford", "F-150", 2015, engine = null, fuel = null))))

    private fun TestScope.phone(): AccountLink {
        val token = InstallToken(SavedToken(), backgroundScope) { server.register() }
        val push = BackendPushRegistrations(server, token, "https://otto.test", "0.6.0", Platform.Android)
        backgroundScope.launch { PushSync(push, MutableStateFlow("fcm-1"), MutableStateFlow(garage), MutableStateFlow(true), { "America/Chicago" }, DebugLog.Off).run() }
        runCurrent()
        assertEquals(listOf("install-1"), server.watching)
        return AccountLink(BackendAccountServer(BearerCalls(server, token), "https://otto.test"), { _, _ -> ProviderToken.Cancelled }, SavedAccount(), NoNameBook, token, VoiceLog {})
    }

    @Test
    fun aPhoneThatDeletesItsAccountRegistersItsCarsForPushesUnderItsNewInstall() = runTest {
        val account = phone()

        assertTrue(account.deleteAccount())
        runCurrent()

        assertEquals(listOf("install-2"), server.watching)
    }

    @Test
    fun aPhoneWhoseInstallWentWithTheAccountRegistersAgainOnceItsTokenIsRefused() = runTest {
        val account = phone()
        server.deleteEveryInstall()

        account.signOut()
        runCurrent()

        assertEquals(listOf("install-2"), server.watching)
    }
}

private class InstallServer : Http {
    private val installs = mutableSetOf<String>()
    private var registered = 0
    val watching = mutableListOf<String>()

    fun register(): String = "install-${++registered}".also(installs::add)

    fun deleteEveryInstall() {
        installs.clear()
        watching.clear()
    }

    override suspend fun send(request: HttpRequest): HttpAnswer {
        val install = request.headers.getValue("Authorization").removePrefix("Bearer ")
        if (install !in installs) return HttpAnswer(401, "")
        when (request.method) {
            HttpMethod.Put -> if ("F-150" in request.json.orEmpty()) watching += install
            HttpMethod.Delete -> deleteEveryInstall()
            else -> error("${request.method} ${request.url} is not expected here")
        }
        return HttpAnswer(204, "")
    }
}
