package app.otto.backend

import app.otto.voice.ComponentReports
import app.otto.voice.KnowledgeLookup
import app.otto.voice.KnowledgePack
import app.otto.voice.OwnerReports
import app.otto.voice.VehicleKey
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import okhttp3.Call
import okhttp3.EventListener
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy

class BackendVehicleKnowledgeTest {
    private val server = MockWebServer().apply { start() }
    private val knowledge = BackendVehicleKnowledge(OkHttpCalls(OkHttpClient()), server.url("/").toString())
    private val m3 = VehicleKey("BMW", "M3", 2011)

    @AfterTest
    fun stop() = server.shutdown()

    private fun answer(fixture: String) {
        server.enqueue(MockResponse().setBody(checkNotNull(javaClass.getResource("/vehicle_knowledge/$fixture.json")).readText()))
    }

    private fun answer(code: Int, body: String = "") {
        server.enqueue(MockResponse().setResponseCode(code).setBody(body))
    }

    @Test
    fun onlyTheMakeModelAndYearLeaveThePhone() = runTest {
        answer("m3-2011")
        knowledge.lookUp(VehicleKey("Ford", "F-150 Super Crew", 2013))
        val request = checkNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals("GET", request.method)
        assertEquals("/vehicle_knowledge?make=Ford&model=F-150%20Super%20Crew&model_year=2013", request.path)
    }

    @Test
    fun aPackBecomesRecallsAndOwnerReports() = runTest {
        answer("m3-2011")
        val pack = (knowledge.lookUp(m3) as KnowledgeLookup.Found).pack
        assertEquals(listOf("M3"), pack.filedUnder)
        assertEquals(Instant.parse("2026-12-13T09:30:00Z"), pack.readAt)
        assertEquals(false, pack.stale)
        assertEquals(listOf("20V017000", "19V472000"), pack.recalls.map { it.campaignNumber })
        val newest = pack.recalls.first()
        assertEquals("AIR BAGS:FRONTAL:DRIVER SIDE:INFLATOR MODULE", newest.component)
        assertEquals(LocalDate.parse("2020-01-15"), newest.reportedOn)
        assertEquals(listOf(false, true), pack.recalls.map { it.parkOutside })
        assertEquals(listOf(listOf("M3"), listOf("M3")), pack.recalls.map { it.filedUnder })
        assertEquals(
            OwnerReports(
                25,
                listOf(
                    ComponentReports("ENGINE", 12, crashes = 0, fires = 1, injuries = 0, deaths = 0, newestFiledOn = LocalDate.parse("2023-09-05")),
                    ComponentReports("AIR BAGS", 7, crashes = 2, fires = 0, injuries = 3, deaths = 0, newestFiledOn = LocalDate.parse("2021-04-02")),
                ),
            ),
            pack.ownerReports,
        )
    }

    @Test
    fun aStaleFamilyMatchWithNoRecordsKeepsItsNamesAndItsDate() = runTest {
        answer("f150-2013-stale")
        assertEquals(
            KnowledgeLookup.Found(
                KnowledgePack(
                    filedUnder = listOf("F-150", "F-150 REGULAR CAB", "F-150 SUPER CREW", "F-150 SUPERCAB"),
                    readAt = Instant.parse("2026-12-01T18:04:11Z"),
                    stale = true,
                    recalls = emptyList(),
                    ownerReports = OwnerReports(0, emptyList()),
                ),
            ),
            knowledge.lookUp(VehicleKey("Ford", "F150", 2013)),
        )
    }

    @Test
    fun aModelNhtsaDoesNotListIsNotMatched() = runTest {
        answer(404, """{"matched_as":"none"}""")
        assertEquals(KnowledgeLookup.NotMatched, knowledge.lookUp(m3))
    }

    @Test
    fun aFailureIsUnavailableWithItsReasonNeverAPackWithNoRecalls() = runTest {
        listOf(
            MockResponse().setResponseCode(503).setBody("""{"status":"unavailable","error":"NHTSA did not answer and no copy is cached"}""") to
                "NHTSA did not answer and the backend has no copy",
            MockResponse().setResponseCode(503) to "NHTSA did not answer and the backend has no copy",
            MockResponse().setResponseCode(401) to "the backend did not accept this install's token",
            MockResponse().setResponseCode(404).setBody("""{"status":404,"error":"Not Found"}""") to
                "the backend answered 404 without saying the model is unknown",
            MockResponse().setResponseCode(500) to "the backend answered 500",
            MockResponse().setBody("""{"matched_as":"exact","recalls":[]}""") to "the backend's answer could not be read",
            MockResponse().setBody("not json") to "the backend's answer could not be read",
        ).forEach { (response, reason) ->
            server.enqueue(response)
            assertEquals(KnowledgeLookup.Unavailable(reason), knowledge.lookUp(m3))
        }
    }

    @Test
    fun aCarTheBackendIsStillFetchingIsLoadingNotUnavailable() = runTest {
        answer(503, """{"status":"loading","error":"NHTSA is still sending this car's records. Try again in a few seconds."}""")
        assertEquals(KnowledgeLookup.Loading, knowledge.lookUp(m3))
    }

    @Test
    fun aLostConnectionIsUnavailable() = runTest {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        assertEquals(KnowledgeLookup.Unavailable("the backend could not be reached"), knowledge.lookUp(m3))
    }

    @Test
    fun cancellingALookupCancelsItsRequest() = runTest {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        val cancelled = AtomicBoolean(false)
        val client = OkHttpClient.Builder().eventListener(
            object : EventListener() {
                override fun canceled(call: Call) = cancelled.set(true)
            },
        ).build()
        val looking = launch { BackendVehicleKnowledge(OkHttpCalls(client), server.url("/").toString()).lookUp(m3) }
        runCurrent()
        checkNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        looking.cancelAndJoin()
        assertTrue(cancelled.get())
    }

    @Test
    fun aRecallNotMarkedAsARecallIsNotRead() = runTest {
        assertUnreadable(m3Answer().replaceFirst("\"evidence\": \"Recall\"", "\"evidence\": \"MakerBulletin\""))
    }

    @Test
    fun aRecallFiledUnderNoModelIsNotRead() = runTest {
        assertUnreadable(m3Answer().replaceFirst("\"filed_under\": [\"M3\"]", "\"filed_under\": []"))
        assertUnreadable(m3Answer().replaceFirst("\"filed_under\": [\"M3\"],", ""))
    }

    private fun m3Answer(): String = checkNotNull(javaClass.getResource("/vehicle_knowledge/m3-2011.json")).readText()

    private suspend fun assertUnreadable(body: String) {
        answer(200, body)
        assertEquals(KnowledgeLookup.Unavailable("the backend's answer could not be read"), knowledge.lookUp(m3))
    }
}
