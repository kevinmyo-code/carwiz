package app.otto.backend

import app.otto.garage.model3d.BuildAnswer
import app.otto.garage.model3d.BuildFailure
import app.otto.garage.model3d.BuildPass
import app.otto.garage.model3d.BuildRefusal
import app.otto.garage.model3d.BuildState
import app.otto.obd.DebugLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest

class BackendCarBuildsTest {
    private val http = FakeHttp()
    private val builds = BackendCarBuilds(http, "https://otto.test/", DebugLog.Off)

    @Test
    fun askingSendsTheNumberOfPhotosAndReadsThePass() = runTest {
        http.answer(201, """{"build_id":"b","state":"waiting","reason":null,"upload":{"url":"https://builder.test/builds/b","pass":"9.x","expires_at":"2026-12-23T14:00:00Z"}}""")

        val pass = assertIs<BuildAnswer.Done<BuildPass>>(builds.ask("b", 84)).value

        assertEquals("https://builder.test/builds/b" to "9.x", pass.url to pass.pass)
        assertEquals("""{"build_id":"b","photos":84}""", http.sent.single().json)
        assertEquals(HttpMethod.Post to "https://otto.test/car_builds", http.sent.single().let { it.method to it.url })
    }

    @Test
    fun aReadyCarComesWithItsPass() = runTest {
        http.answer(200, """{"state":"ready","reason":null,"car":{"url":"https://builder.test/builds/b","pass":"9.y"},"finished_builds":1}""")

        val ready = assertIs<BuildState.Ready>(assertIs<BuildAnswer.Done<BuildState>>(builds.state("b")).value)

        assertEquals("9.y", ready.car.pass)
        assertEquals("https://otto.test/car_builds/b", http.sent.single().url)
    }

    @Test
    fun aFailedBuildKeepsItsReason() = runTest {
        listOf("no_car_found" to BuildFailure.NoCarFound, "front_not_known" to BuildFailure.FrontNotKnown, "builder_silent" to BuildFailure.BuilderBroke, "new_reason" to BuildFailure.BuilderBroke).forEach { (reason, why) ->
            http.answer(200, """{"state":"failed","reason":"$reason"}""")
            assertEquals(BuildAnswer.Done(BuildState.Failed(why)), builds.state("b"), reason)
        }
    }

    @Test
    fun aRefusalKeepsItsMeaning() = runTest {
        listOf(
            Triple(429, "daily_limit", BuildRefusal.DailyLimit),
            Triple(429, "all_installs_limit", BuildRefusal.EveryoneLimit),
            Triple(409, "one_at_a_time", BuildRefusal.OneAtATime),
            Triple(409, "build_is_over", BuildRefusal.Over),
            Triple(404, "no_build", BuildRefusal.Gone),
            Triple(503, "builder_not_configured", BuildRefusal.NotSetUp),
            Triple(403, "app_check", BuildRefusal.AppCheck),
            Triple(500, "x", BuildRefusal.NoAnswer),
        ).forEach { (status, error, why) ->
            http.answer(status, """{"error":"$error"}""")
            assertEquals(BuildAnswer.Refused(why), builds.ask("b", 84), error)
        }
    }

    @Test
    fun aBuildIsGivenUpOnceTheServerAnswers() = runTest {
        listOf(204 to true, 404 to true, 503 to false).forEach { (status, heard) ->
            http.answer(status)
            assertEquals(heard, builds.giveUp("b"), "$status")
        }
        assertEquals(HttpMethod.Delete to "https://otto.test/car_builds/b", http.sent.first().let { it.method to it.url })
        http.unreachable = true
        assertEquals(false, builds.giveUp("b"))
    }

    @Test
    fun anAnswerThatCannotBeReadIsNoAnswer() = runTest {
        listOf("<html>", "[]", """{"state":"ready"}""", """{"state":"new"}""").forEach { body ->
            http.answer(200, body)
            assertEquals(BuildAnswer.Refused(BuildRefusal.NoAnswer), builds.state("b"), body)
        }
        http.unreachable = true
        assertEquals(BuildAnswer.Refused(BuildRefusal.NoAnswer), builds.state("b"))
    }
}
