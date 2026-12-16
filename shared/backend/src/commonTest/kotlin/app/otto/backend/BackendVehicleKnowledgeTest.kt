package app.otto.backend

import app.otto.voice.KnowledgeLookup
import app.otto.voice.VehicleKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class BackendVehicleKnowledgeTest {
    private val http = FakeHttp()
    private val knowledge = BackendVehicleKnowledge(http, "https://otto.test/")
    private val m3 = VehicleKey("BMW", "M3", 2011)

    @Test
    fun onlyTheMakeModelAndYearLeaveThePhone() = runTest {
        http.answer(404, """{"matched_as":"none"}""")
        knowledge.lookUp(VehicleKey("Ford", "F-150 Super Crew", 2013))
        val sent = http.sent.single()
        assertEquals(HttpMethod.Get to "https://otto.test/vehicle_knowledge", sent.method to sent.url)
        assertEquals(listOf("make" to "Ford", "model" to "F-150 Super Crew", "model_year" to "2013"), sent.query)
        assertEquals(emptyMap(), sent.headers)
    }

    @Test
    fun aModelNhtsaDoesNotListIsNotMatched() = runTest {
        http.answer(404, """{"matched_as":"none"}""")
        assertEquals(KnowledgeLookup.NotMatched, knowledge.lookUp(m3))
    }

    @Test
    fun aCarTheBackendIsStillFetchingIsLoading() = runTest {
        http.answer(503, """{"status":"loading"}""")
        assertEquals(KnowledgeLookup.Loading, knowledge.lookUp(m3))
    }

    @Test
    fun aFailureIsUnavailableWithItsReason() = runTest {
        listOf(
            503 to "" to "NHTSA did not answer and the backend has no copy",
            401 to "" to "the backend did not accept this install's token",
            404 to """{"status":404}""" to "the backend answered 404 without saying the model is unknown",
            500 to "" to "the backend answered 500",
            200 to "not json" to "the backend's answer could not be read",
        ).forEach { (answer, reason) ->
            http.answer(answer.first, answer.second)
            assertEquals(KnowledgeLookup.Unavailable(reason), knowledge.lookUp(m3))
        }
    }

    @Test
    fun aLostConnectionIsUnavailable() = runTest {
        http.unreachable = true
        assertEquals(KnowledgeLookup.Unavailable("the backend could not be reached"), knowledge.lookUp(m3))
    }

    @Test
    fun anAnswerWhoseBodyCannotBeReadIsUnreachable() = runTest {
        http.answerWithUnreadBody(200)
        assertEquals(KnowledgeLookup.Unavailable("the backend could not be reached"), knowledge.lookUp(m3))
    }
}
