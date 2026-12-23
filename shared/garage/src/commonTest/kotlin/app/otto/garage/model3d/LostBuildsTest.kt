package app.otto.garage.model3d

import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

private val truck = CarId("truck")
private val gti = CarId("gti")

@OptIn(ExperimentalCoroutinesApi::class)
class LostBuildsTest {
    private val server = ServerWithItsRules()
    private val files = PhoneFiles()

    @Test
    fun aBuildWhoseStartAnswerWasLostIsFetchedWhenItIsReady() = runTest {
        server.losesTheNextStartAnswer = true
        val builds = builds()
        builds.start(truck)
        runCurrent()
        assertEquals(CarBuildProgress.Stopped(BuildStop.Refused(BuildRefusal.NoAnswer)), builds.progress.value[truck])
        assertEquals(1, server.paidBuilds.size)

        server.finishAll()
        builds.resume()
        advanceTimeBy(10.minutes)
        assertEquals(CarBuildProgress.Done, builds.progress.value[truck])
        assertEquals(listOf(truck), files.kept)
        assertEquals(1, server.paidBuilds.size)
    }

    @Test
    fun aCarThatTheBuilderNoLongerHasEndsTheBuildAndTheNextOneIsNew() = runTest {
        val builds = builds()
        builds.start(truck)
        runCurrent()
        server.finishAll()
        server.carsAtTheDesk.clear()
        advanceTimeBy(1.hours)
        assertEquals(CarBuildProgress.Stopped(BuildStop.Refused(BuildRefusal.Gone)), builds.progress.value[truck])

        builds.start(truck)
        runCurrent()
        server.finishAll()
        advanceTimeBy(1.hours)
        assertEquals(CarBuildProgress.Done, builds.progress.value[truck])
        assertEquals(2, server.paidBuilds.size)
    }

    @Test
    fun anAppKilledBeforeTheBuilderDeletedTheCarIsDone() = runTest {
        val firstRun = Job()
        server.hangsOnDelete = true
        builds(CoroutineScope(coroutineContext + firstRun)).start(truck)
        runCurrent()
        server.finishAll()
        advanceTimeBy(1.hours)
        assertEquals(listOf(truck), files.kept)
        firstRun.cancelAndJoin()

        val reopened = builds()
        reopened.resume()
        advanceTimeBy(1.hours)
        assertNull(reopened.progress.value[truck])
    }

    @Test
    fun startingOverLetsTheUserBuildAgain() = runTest {
        val builds = builds()
        stopAfterOnePhoto(builds)

        builds.forget(truck)
        builds.start(truck)
        runCurrent()
        assertEquals(CarBuildProgress.Building, builds.progress.value[truck])
        assertEquals(1, server.paidBuilds.size)
    }

    @Test
    fun aBuildGivenUpWithNoConnectionIsToldToTheServerLater() = runTest {
        val builds = builds()
        stopAfterOnePhoto(builds)
        server.unreachable = true
        builds.forget(truck)
        builds.start(gti)
        runCurrent()
        assertEquals(CarBuildProgress.Stopped(BuildStop.Refused(BuildRefusal.NoAnswer)), builds.progress.value[gti])

        server.unreachable = false
        builds().start(gti)
        runCurrent()
        assertEquals(1, server.paidBuilds.size)
    }

    @Test
    fun aReopenedAppGivesUpTheBuildAndDoesNotGoOnWithIt() = runTest {
        val builds = builds()
        stopAfterOnePhoto(builds)
        builds.forget(truck)

        val reopened = builds()
        reopened.resume()
        runCurrent()
        assertNull(reopened.progress.value[truck])
        assertEquals(emptyMap(), files.saved())
        assertEquals(1, server.asked.size)
    }

    @Test
    fun photosThatTheBuilderRefusesLeaveRoomForNewOnes() = runTest {
        val builds = builds()
        server.refusesPhotos = true
        builds.start(truck)
        runCurrent()
        assertEquals(CarBuildProgress.Stopped(BuildStop.Failed(BuildFailure.PhotosUnreadable)), builds.progress.value[truck])

        server.refusesPhotos = false
        builds.start(truck)
        runCurrent()
        assertEquals(CarBuildProgress.Building, builds.progress.value[truck])
    }

    private fun TestScope.stopAfterOnePhoto(builds: CarBuilds) {
        server.losesPhotosAfter = 1
        builds.start(truck)
        advanceTimeBy(1.minutes)
        server.losesPhotosAfter = null
        assertEquals(CarBuildProgress.Stopped(BuildStop.Refused(BuildRefusal.NoAnswer)), builds.progress.value[truck])
        assertEquals(0, server.paidBuilds.size)
    }

    private fun TestScope.builds(scope: CoroutineScope = backgroundScope) = CarBuilds(server, server, files, scope) { "build-${testScheduler.currentTime}" }
}

private class ServerWithItsRules : CarBuildServer, CarBuildDesk {
    private val rows = linkedMapOf<String, String>()
    val asked = mutableListOf<String>()
    val paidBuilds = mutableListOf<String>()
    val carsAtTheDesk = mutableSetOf<String>()
    var losesTheNextStartAnswer = false
    var hangsOnDelete = false
    var unreachable = false
    var refusesPhotos = false
    var losesPhotosAfter: Int? = null
    private var photos = 0

    fun finishAll() {
        for (build in paidBuilds.filter { rows[it] == "waiting" }) {
            rows[build] = "ready"
            carsAtTheDesk += build
        }
    }

    override suspend fun ask(build: String, photos: Int): BuildAnswer<BuildPass> {
        asked += build
        return when {
            unreachable -> BuildAnswer.Refused(BuildRefusal.NoAnswer)
            rows[build] == "waiting" -> BuildAnswer.Done(BuildPass(build, "p"))
            build in rows -> BuildAnswer.Refused(BuildRefusal.Over)
            "waiting" in rows.values -> BuildAnswer.Refused(BuildRefusal.OneAtATime)
            else -> BuildAnswer.Done(BuildPass(build, "p")).also { rows[build] = "waiting" }
        }
    }

    override suspend fun state(build: String): BuildAnswer<BuildState> = when (rows[build]) {
        null -> BuildAnswer.Refused(BuildRefusal.Gone)
        "ready" -> BuildAnswer.Done(BuildState.Ready(BuildPass(build, "c")))
        else -> BuildAnswer.Done(BuildState.Working)
    }

    override suspend fun giveUp(build: String): Boolean {
        if (!unreachable && rows[build] == "waiting") rows[build] = "failed"
        return !unreachable
    }

    override suspend fun send(to: BuildPass, file: BuildFile): SendAnswer = when {
        to.url in paidBuilds -> SendAnswer.AlreadyStarted
        refusesPhotos -> SendAnswer.Refused
        losesPhotosAfter?.let { photos >= it } == true -> SendAnswer.NoAnswer
        else -> SendAnswer.Kept.also { photos++ }
    }

    override suspend fun start(build: BuildPass): StartAnswer {
        if (build.url !in paidBuilds) paidBuilds += build.url
        if (!losesTheNextStartAnswer) return StartAnswer.Started
        losesTheNextStartAnswer = false
        return StartAnswer.NoAnswer
    }

    override suspend fun fetch(from: BuildPass, into: String) = if (from.url in carsAtTheDesk) FetchAnswer.Fetched else FetchAnswer.Gone

    override suspend fun delete(car: BuildPass) {
        carsAtTheDesk -= car.url
        if (hangsOnDelete) awaitCancellation()
    }
}

private class PhoneFiles : CarBuildFiles {
    private val builds = mutableMapOf<CarId, SavedBuild>()
    val kept = mutableListOf<CarId>()

    override suspend fun walk(car: CarId) = WalkFiles(BuildFile("walk.json", "/w/walk.json"), List(20) { BuildFile("low-0$it.jpg", "/w/$it") })

    override suspend fun keep(car: CarId, fetch: suspend (into: String) -> FetchAnswer): KeptCar = when (fetch("/t")) {
        FetchAnswer.Fetched -> KeptCar.Kept.also { kept += car }
        FetchAnswer.Gone -> KeptCar.Gone
        FetchAnswer.NoAnswer -> KeptCar.NotFetched
    }

    override suspend fun saved() = builds.toMap()

    override suspend fun save(car: CarId, build: SavedBuild) {
        builds[car] = build
    }

    override suspend fun forget(car: CarId) {
        builds -= car
    }

    override suspend fun forgetAll() = builds.clear()
}
