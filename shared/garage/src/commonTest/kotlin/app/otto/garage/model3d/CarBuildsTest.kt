package app.otto.garage.model3d

import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

private val truck = CarId("truck")
private val photos = listOf(BuildFile("low-000.jpg", "/w/0"), BuildFile("low-001.jpg", "/w/1"))
private val record = BuildFile("walk.json", "/w/walk.json")
private val wholeWalk = photos.map { it.name } + record.name

@OptIn(ExperimentalCoroutinesApi::class)
class CarBuildsTest {
    private val builder = PretendBuilder()
    private val files = PretendFiles()

    @Test
    fun aWalkBecomesACarOnThePhone() = runTest {
        val builds = builds()
        builds.start(truck)
        runCurrent()

        assertEquals(CarBuildProgress.Building, builds.progress.value[truck])
        assertEquals(listOf(2), builder.askedPhotos)
        assertEquals(wholeWalk, builder.sent)

        builder.state = BuildState.Ready(BuildPass("car", "p"))
        advanceTimeBy(1.hours)

        assertEquals(CarBuildProgress.Done, builds.progress.value[truck])
        assertEquals(listOf(truck), files.kept)
        assertEquals(listOf("car"), builder.deleted)
        assertTrue(files.builds.isEmpty())
    }

    @Test
    fun aStoppedUploadGoesOnWhereItWas() = runTest {
        builder.unreachableAfter = 1
        val first = builds()
        first.start(truck)
        advanceTimeBy(1.hours)

        assertEquals(CarBuildProgress.Stopped(BuildStop.Refused(BuildRefusal.NoAnswer)), first.progress.value[truck])
        assertEquals(setOf("low-000.jpg"), files.builds.getValue(truck).sent)

        builder.unreachableAfter = null
        builds().resume()
        runCurrent()

        assertEquals(wholeWalk, builder.sent)
        assertEquals(1, builder.askedIds.distinct().size)
    }

    @Test
    fun aStartedBuildIsNotSentAgain() = runTest {
        files.builds[truck] = SavedBuild("b", photos.map { it.name }.toSet(), started = true)
        val builds = builds()
        builds.resume()
        runCurrent()

        assertEquals(CarBuildProgress.Building, builds.progress.value[truck])
        assertTrue(builder.sent.isEmpty() && builder.askedIds.isEmpty())
    }

    @Test
    fun photosThatDidNotArriveAreSentAgain() = runTest {
        builder.starts += StartAnswer.Missing(setOf("low-001.jpg"))
        val builds = builds()
        builds.start(truck)
        runCurrent()

        assertEquals(wholeWalk + listOf("low-001.jpg", "walk.json"), builder.sent)
        assertEquals(CarBuildProgress.Building, builds.progress.value[truck])
    }

    @Test
    fun anExpiredPassIsRenewed() = runTest {
        builder.expiresOnce = true
        val builds = builds()
        builds.start(truck)
        runCurrent()

        assertEquals(2, builder.askedIds.size)
        assertEquals(CarBuildProgress.Building, builds.progress.value[truck])
    }

    @Test
    fun aFailedBuildSaysWhyAndTheNextOneIsNew() = runTest {
        builder.state = BuildState.Failed(BuildFailure.NoCarFound)
        val builds = builds()
        builds.start(truck)
        runCurrent()
        assertEquals(CarBuildProgress.Stopped(BuildStop.Failed(BuildFailure.NoCarFound)), builds.progress.value[truck])

        builds.start(truck)
        runCurrent()
        assertEquals(2, builder.askedIds.distinct().size)
    }

    @Test
    fun aRefusalIsShownAndCostsNoUpload() = runTest {
        builder.refusal = BuildRefusal.DailyLimit
        val builds = builds()
        builds.start(truck)
        runCurrent()

        assertEquals(CarBuildProgress.Stopped(BuildStop.Refused(BuildRefusal.DailyLimit)), builds.progress.value[truck])
        assertTrue(builder.sent.isEmpty())
    }

    @Test
    fun aLostConnectionWhileItBuildsChangesNothing() = runTest {
        val builds = builds()
        builds.start(truck)
        runCurrent()
        builder.state = null
        advanceTimeBy(1.hours)

        assertEquals(CarBuildProgress.Building, builds.progress.value[truck])
    }

    @Test
    fun aCarThatDidNotArriveIsFetchedAgainAndStaysAtTheBuilderUntilThen() = runTest {
        builder.state = BuildState.Ready(BuildPass("car", "p"))
        files.answers += KeptCar.NotFetched
        val builds = builds()
        builds.start(truck)
        advanceTimeBy(1.hours)

        assertEquals(CarBuildProgress.Done, builds.progress.value[truck])
        assertEquals(1, builder.deleted.size)
    }

    @Test
    fun deletingTheCarStopsItsBuild() = runTest {
        val builds = builds()
        builds.start(truck)
        runCurrent()
        builds.forget(truck)
        val asked = builder.looks
        advanceTimeBy(1.hours)

        assertEquals(asked, builder.looks)
        assertNull(builds.progress.value[truck])
        assertTrue(files.builds.isEmpty())
    }

    @Test
    fun aNewPhotoClearsOnlyABuildThatFailedBecauseOfItsPhotos() = runTest {
        val builds = builds()
        builds.start(truck)
        runCurrent()
        builds.photographed(truck)
        assertEquals(CarBuildProgress.Building, builds.progress.value[truck])

        builder.state = BuildState.Failed(BuildFailure.NoCarFound)
        advanceTimeBy(1.hours)
        builds.photographed(truck)
        assertNull(builds.progress.value[truck])
    }

    @Test
    fun aBuildIdIsWhatTheBackendTakes() = assertTrue(newBuildId().matches(Regex("[A-Za-z0-9_-]{22}")))

    private fun TestScope.builds(): CarBuilds {
        var made = 0
        return CarBuilds(builder, builder, files, backgroundScope) { "build-${made++}" }
    }
}

private class PretendBuilder : CarBuildServer, CarBuildDesk {
    val askedIds = mutableListOf<String>()
    val askedPhotos = mutableListOf<Int>()
    val sent = mutableListOf<String>()
    val starts = ArrayDeque<StartAnswer>()
    val deleted = mutableListOf<String>()
    var looks = 0
    var state: BuildState? = BuildState.Working
    var refusal: BuildRefusal? = null
    var unreachableAfter: Int? = null
    var expiresOnce = false

    override suspend fun ask(build: String, photos: Int): BuildAnswer<BuildPass> {
        askedIds += build
        askedPhotos += photos
        return refusal?.let { BuildAnswer.Refused(it) } ?: BuildAnswer.Done(BuildPass(build, "p"))
    }

    override suspend fun state(build: String): BuildAnswer<BuildState> {
        looks++
        return state?.let { BuildAnswer.Done(it) } ?: BuildAnswer.Refused(BuildRefusal.NoAnswer)
    }

    override suspend fun giveUp(build: String) = true

    override suspend fun send(to: BuildPass, file: BuildFile): SendAnswer {
        if (unreachableAfter?.let { sent.size >= it } == true) return SendAnswer.NoAnswer
        if (expiresOnce && sent.size == 1) {
            expiresOnce = false
            return SendAnswer.PassExpired
        }
        sent += file.name
        return SendAnswer.Kept
    }

    override suspend fun start(build: BuildPass): StartAnswer = starts.removeFirstOrNull() ?: StartAnswer.Started

    override suspend fun fetch(from: BuildPass, into: String) = FetchAnswer.Fetched

    override suspend fun delete(car: BuildPass) {
        deleted += car.url
    }
}

private class PretendFiles : CarBuildFiles {
    val builds = mutableMapOf<CarId, SavedBuild>()
    val kept = mutableListOf<CarId>()
    val answers = ArrayDeque<KeptCar>()

    override suspend fun walk(car: CarId) = WalkFiles(record, photos)

    override suspend fun keep(car: CarId, fetch: suspend (into: String) -> FetchAnswer): KeptCar {
        val answer = answers.removeFirstOrNull() ?: if (fetch("/t") == FetchAnswer.Fetched) KeptCar.Kept else KeptCar.NotFetched
        if (answer == KeptCar.Kept) kept += car
        return answer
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
