package app.otto.ui

import android.Manifest
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import app.otto.car3d.FakeCarBuilder
import app.otto.car3d.carBuilds
import app.otto.garage.model3d.BuildFailure
import app.otto.garage.model3d.BuildState
import app.otto.garage.model3d.Car3dShelf
import app.otto.garage.model3d.FEWEST_WALK_PHOTOS
import app.otto.garage.walk.CarWalkFolder
import app.otto.garage.walk.CarWalking
import app.otto.garage.walk.WalkRing
import app.otto.model.CarId
import app.otto.storage.car3dFolder
import app.otto.storage.carBuildFolder
import app.otto.storage.carWalkFolder
import app.otto.theme.OttoTheme
import app.otto.walk.FakeWalkCamera
import app.otto.walk.FakeWalkMotion
import app.otto.walk.PICTURE
import app.otto.walk.WalkCameraFailure
import app.otto.walk.WalkGear
import app.otto.walk.takeAPhoto
import app.otto.walk.walkFrame
import app.otto.walk.walkShot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

private const val START_HEADING = 200.0
private const val NO_ROOM = "This phone is almost full. Free up some space and try again. Your photos are safe."

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h780dp")
class CarWalkRouteTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val app = RuntimeEnvironment.getApplication()
    private val gti = car("GTI")
    private var room = CarWalkFolder.WALK_BYTES
    private val folder = carWalkFolder(app.filesDir, Dispatchers.Unconfined, room = { room })
    private val camera = FakeWalkCamera()
    private var motion = FakeWalkMotion()
    private var shown by mutableStateOf(true)
    private var backs = 0
    private var builds = 0
    private val dropped = mutableListOf<CarId>()
    private val builder = FakeCarBuilder()
    private var build = {}

    private fun open() {
        val scope = CoroutineScope(Dispatchers.Main.immediate)
        val models = car3dFolder(app.filesDir, Dispatchers.Unconfined)
        val carBuilds = carBuilds(carBuildFolder(app.filesDir, folder, models), builder, scope)
        val viewModel = CarWalking(folder, scope, { dropped += it }, carBuilds::photographed)
        val shelf = Car3dShelf(models, carBuilds, scope)
        build = { shelf.build(gti.id) }
        compose.setContent {
            OttoTheme { if (shown) CarWalkRoute(gti, viewModel, shelf, WalkGear(camera, motion), onBuild = { builds++ }, onBack = { backs++ }, Modifier.fillMaxSize()) }
        }
        compose.waitForIdle()
    }

    private fun allowTheCamera() = shadowOf(app).grantPermissions(Manifest.permission.CAMERA)

    private fun tap(text: String) {
        compose.onNodeWithText(text).performClick()
        compose.waitForIdle()
    }

    private fun sees(text: String) = compose.onNodeWithText(text).assertExists()

    private fun aim(bearing: Double, ring: WalkRing, turnRate: Double = 5.0) {
        motion.aim(START_HEADING + bearing, ring.pitch.run { (start + endInclusive) / 2 }, turnRate)
        compose.waitForIdle()
    }

    private fun standInFront(ring: WalkRing = WalkRing.Low) {
        aim(0.0, ring)
        tap("I'm in front")
    }

    private fun walkAround(ring: WalkRing) = repeat(36) { aim(it * 10.0, ring) }.also { aim(0.0, ring) }

    @Test
    fun aWalkFromStartToBuild() {
        allowTheCamera()
        open()
        sees("Stand in front of the car and tap Start.")
        assertFalse(camera.running)
        tap("Start")
        assertTrue(camera.running)
        compose.onNodeWithTag(PICTURE).assertExists()
        sees("Stand in front of the car")
        standInFront()
        sees("Keep walking")
        sees("Lap 1 of 3")
        aim(0.0, WalkRing.Low)
        aim(10.0, WalkRing.Low)
        sees("2 photos")
        compose.onNodeWithContentDescription("Photos on this lap: 2 of 36").assertExists()
        walkAround(WalkRing.Low)
        sees("Lap 1 is done")
        sees("Hold the phone at eye level.")
        assertEquals(36, camera.takes)
        aim(0.0, WalkRing.Eye)
        assertEquals(36, camera.takes)
        tap("Start lap 2")
        walkAround(WalkRing.Eye)
        tap("Start lap 3")
        sees("Hold the phone up high and tilt it down at the car.")
        walkAround(WalkRing.High)
        sees("You got all the way around, three times.")
        sees("108 photos")
        assertFalse(camera.running)
        compose.onNodeWithText("Fill the gaps").assertDoesNotExist()

        tap("Make the 3D car")
        sees("Otto's server at Modal, a cloud company, builds the 3D car. The photos can show your license plate and your home. They are deleted from the server when the build ends.")
        tap("Cancel")
        assertEquals(0, builds)
        tap("Make the 3D car")
        tap("Send")
        assertEquals(1, builds)
        val record = checkNotNull(runBlocking { folder.read(gti.id) })
        assertEquals(walkFrame, record.frame)
        assertEquals(108, record.shots.size)
        assertEquals(90.0, record.shots.first { it.file == "eye-009.jpg" }.heading)
    }

    @Test
    fun aWalkWithTooFewPhotosCannotBeBuilt() {
        runBlocking { repeat(FEWEST_WALK_PHOTOS - 1) { folder.keep(gti.id, walkShot(slot = it), ::takeAPhoto) } }
        open()
        compose.onNodeWithText("Make the 3D car").assertIsNotEnabled()
    }

    @Test
    fun hintsAreSaidAloudPolitely() {
        allowTheCamera()
        open()
        tap("Start")
        standInFront()
        repeat(4) { aim(0.0, WalkRing.High, turnRate = 60.0) }
        val spoken = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        compose.onNode(spoken and (hasText("Tilt the phone up") or hasAnyDescendant(hasText("Tilt the phone up")))).assertExists()
        repeat(4) { aim(0.0, WalkRing.Low, turnRate = 60.0) }
        compose.onNode(spoken and hasText("Slow down")).assertExists()
        assertEquals(0, camera.takes)
    }

    @Test
    fun finishingEarlySaysWhatIsMissingAndTheGapsCanBeFilledLater() {
        allowTheCamera()
        open()
        tap("Start")
        standInFront()
        (0..23).forEach { aim(it * 10.0, WalkRing.Low) }
        tap("Finish")
        sees("Some parts are still missing.")
        sees("Low lap")
        sees("driver side, front")
        sees("Eye level lap")
        tap("Fill the gaps")
        sees("Stand in front of the car")
        sees("Lap 1 of 3")
        standInFront()
        aim(0.0, WalkRing.Low)
        sees("Go right to the front")
        (35 downTo 24).forEach { aim(it * 10.0, WalkRing.Low) }
        aim(230.0, WalkRing.Low)
        sees("Lap 1 is done")
        assertEquals(36, camera.takes)
    }

    @Test
    fun leavingMidWalkKeepsThePhotosForNextTime() {
        allowTheCamera()
        open()
        tap("Start")
        standInFront()
        (0..4).forEach { aim(it * 10.0, WalkRing.Low) }
        shown = false
        compose.waitForIdle()
        assertFalse(camera.running)
        shown = true
        compose.waitForIdle()
        sees("5 photos")
        sees("Fill the gaps")
    }

    @Test
    fun aPhoneCallMidWalkStopsTheCameraAndKeepsThePhotos() {
        allowTheCamera()
        open()
        tap("Start")
        standInFront()
        aim(0.0, WalkRing.Low)
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()
        assertFalse(camera.running)
        sees("1 photo")
    }

    @Test
    fun startingOverAsksFirstThenDeletesThePhotos() {
        runBlocking { folder.keep(gti.id, walkShot(slot = 0), ::takeAPhoto) }
        open()
        tap("Start over")
        sees("This deletes the photos you took of this car.")
        tap("Cancel")
        sees("1 photo")
        tap("Start over")
        tap("Delete")
        sees("Start")
        assertEquals(null, runBlocking { folder.read(gti.id) })
        assertEquals(listOf(gti.id), dropped)
    }

    private fun aBuildFails(why: BuildFailure) {
        builder.state = BuildState.Failed(why)
        build()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Your 3D car isn't ready").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun photosThatMadeNoCarAreNotSentAgain() {
        runBlocking { WalkRing.entries.forEach { ring -> repeat(36) { folder.keep(gti.id, walkShot(ring, it), ::takeAPhoto) } } }
        open()
        sees("Make the 3D car")
        aBuildFails(BuildFailure.NoCarFound)
        sees("Otto didn't find the car. Walk again with the whole car in each photo.")
        compose.onNodeWithText("Make the 3D car").assertDoesNotExist()
        tap("Start over")
        sees("This deletes the photos you took of this car.")
    }

    @Test
    fun aNewPhotoLetsTheUserBuildAgain() {
        allowTheCamera()
        runBlocking { repeat(FEWEST_WALK_PHOTOS) { folder.keep(gti.id, walkShot(slot = it), ::takeAPhoto) } }
        open()
        aBuildFails(BuildFailure.TooFewPhotosPlaced)
        compose.onNodeWithText("Make the 3D car").assertDoesNotExist()
        tap("Fill the gaps")
        standInFront()
        aim(200.0, WalkRing.Low)
        tap("Finish")
        sees("${FEWEST_WALK_PHOTOS + 1} photos")
        compose.onNodeWithText("Your 3D car isn't ready").assertDoesNotExist()
        sees("Make the 3D car")
    }

    @Test
    fun aRefusedCameraSaysHowToAllowIt() {
        open()
        tap("Start")
        val asked = shadowOf(compose.activity).lastRequestedPermission
        assertEquals(listOf(Manifest.permission.CAMERA), asked.requestedPermissions.toList())
        compose.runOnUiThread { compose.activity.onRequestPermissionsResult(asked.requestCode, asked.requestedPermissions, intArrayOf(-1)) }
        sees("Otto needs the camera to take the photos. Allow it in your phone's settings.")
        sees("App settings")
        assertFalse(camera.running)
    }

    @Test
    fun aPhoneWithoutTheSensorsSaysSo() {
        motion = FakeWalkMotion(isOnThisPhone = false)
        open()
        tap("Start")
        sees("This phone can't tell which way it is turned, so Otto can't guide you around the car.")
    }

    @Test
    fun aCameraThatStopsSaysSoAndKeepsThePhotos() {
        allowTheCamera()
        open()
        tap("Start")
        standInFront()
        aim(0.0, WalkRing.Low)
        camera.broken.complete(WalkCameraFailure("another app took the camera"))
        compose.waitForIdle()
        sees("The camera stopped. Your photos are safe. Try again.")
        sees("1 photo")
    }

    @Test
    fun oneMissedPhotoIsTakenAgainAndThreeInARowStopTheWalk() {
        allowTheCamera()
        open()
        tap("Start")
        standInFront()
        camera.onTake = { throw WalkCameraFailure("blurred") }
        aim(0.0, WalkRing.Low)
        aim(0.0, WalkRing.Low)
        camera.onTake = ::takeAPhoto
        aim(0.0, WalkRing.Low)
        sees("1 photo")
        camera.onTake = { throw WalkCameraFailure("blurred") }
        repeat(3) { aim(10.0, WalkRing.Low) }
        sees("The camera stopped. Your photos are safe. Try again.")
    }

    @Test
    fun aFullPhoneSaysSoBeforeTheWalk() {
        allowTheCamera()
        room = CarWalkFolder.WALK_BYTES - 1
        open()
        tap("Start")
        sees(NO_ROOM)
        assertFalse(camera.running)
    }

    @Test
    fun aPhoneThatFillsUpMidWalkSaysSoAndKeepsThePhotos() {
        allowTheCamera()
        open()
        tap("Start")
        standInFront()
        aim(0.0, WalkRing.Low)
        room = 0
        camera.onTake = { throw WalkCameraFailure("no space left") }
        repeat(3) { aim(10.0, WalkRing.Low) }
        sees(NO_ROOM)
        sees("1 photo")
    }

    @Test
    fun aDamagedWalkOffersOnlyToStartOver() {
        runBlocking { folder.keep(gti.id, walkShot(slot = 0), ::takeAPhoto) }
        app.filesDir.walk().first { it.name == "walk.json" }.writeText("{")
        open()
        sees("Couldn't read the photos of this car. Start over to take new ones.")
        tap("Start over")
        sees("Start")
    }

    @Test
    fun backLeavesTheWalk() {
        open()
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }
}
