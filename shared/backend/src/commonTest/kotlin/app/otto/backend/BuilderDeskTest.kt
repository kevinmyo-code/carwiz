package app.otto.backend

import app.otto.garage.model3d.BuildFile
import app.otto.garage.model3d.BuildPass
import app.otto.garage.model3d.FetchAnswer
import app.otto.garage.model3d.SendAnswer
import app.otto.garage.model3d.StartAnswer
import app.otto.obd.DebugLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class BuilderDeskTest {
    private val http = FakeHttp()
    private val transfers = FakeTransfers()
    private val desk = BuilderDesk(http, transfers, DebugLog.Off)
    private val build = BuildPass("https://builder.test/builds/b", "9.x")

    @Test
    fun aPhotoGoesToItsPlaceWithThePass() = runTest {
        assertEquals(SendAnswer.Kept, desk.send(build, BuildFile("low-000.jpg", "/walk/low-000.jpg")))

        assertEquals(Triple("/walk/low-000.jpg", "https://builder.test/builds/b/photos/low-000.jpg", mapOf("Authorization" to "Bearer 9.x")), transfers.sent.single())
    }

    @Test
    fun eachAnswerToAPhotoKeepsItsMeaning() = runTest {
        listOf(401 to SendAnswer.PassExpired, 409 to SendAnswer.AlreadyStarted, 400 to SendAnswer.Refused, 413 to SendAnswer.Refused, 500 to SendAnswer.NoAnswer).forEach { (status, meaning) ->
            transfers.status = status
            assertEquals(meaning, desk.send(build, BuildFile("walk.json", "/w")), "$status")
        }
        transfers.unreachable = true
        assertEquals(SendAnswer.NoAnswer, desk.send(build, BuildFile("walk.json", "/w")))
    }

    @Test
    fun aStartNamesTheMissingPhotosAndARepeatIsStarted() = runTest {
        http.answer(202)
        http.answer(409, """{"error":"already_started"}""")
        http.answer(409, """{"error":"photos_missing","missing":["low-001.jpg"]}""")
        http.answer(401, """{"error":"pass"}""")
        http.answer(400, """{"error":"walk.json is damaged"}""")
        http.answer(502, "<html>")

        assertEquals(
            listOf(StartAnswer.Started, StartAnswer.Started, StartAnswer.Missing(setOf("low-001.jpg")), StartAnswer.PassExpired, StartAnswer.Refused, StartAnswer.NoAnswer),
            List(6) { desk.start(build) },
        )
        assertEquals("https://builder.test/builds/b/start", http.sent.first().url)
    }

    @Test
    fun theCarIsFetchedIntoItsFileAndThenDeleted() = runTest {
        listOf(200 to FetchAnswer.Fetched, 404 to FetchAnswer.Gone, 500 to FetchAnswer.NoAnswer).forEach { (status, meaning) ->
            transfers.status = status
            assertEquals(meaning, desk.fetch(build, "/car.zip"), "$status")
        }
        assertEquals("/car.zip", transfers.fetched.first())

        http.answer(204)
        desk.delete(build)
        assertEquals(HttpMethod.Delete to "https://builder.test/builds/b", http.sent.single().let { it.method to it.url })
    }
}

private class FakeTransfers : FileTransfers {
    val sent = mutableListOf<Triple<String, String, Map<String, String>>>()
    val fetched = mutableListOf<String>()
    var status = 204
    var unreachable = false

    override suspend fun send(file: String, url: String, headers: Map<String, String>): HttpAnswer {
        if (unreachable) throw TransportException("the connection dropped", null)
        sent += Triple(file, url, headers)
        return HttpAnswer(status, "")
    }

    override suspend fun fetch(url: String, headers: Map<String, String>, into: String): Int {
        fetched += into
        return status
    }
}
