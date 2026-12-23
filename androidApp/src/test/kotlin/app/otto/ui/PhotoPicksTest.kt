package app.otto.ui

import android.Manifest
import android.content.pm.PackageManager
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.otto.storage.forgetSharedPaths
import app.otto.theme.OttoTheme
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class PhotoPicksTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val app = RuntimeEnvironment.getApplication()
    private val troubles = mutableListOf<PhotoTrouble>()

    @BeforeTest
    fun thePhoneHasACamera() {
        forgetSharedPaths()
        shadowOf(app.packageManager).setSystemFeature(PackageManager.FEATURE_CAMERA_ANY, true)
    }

    private fun takeAPhoto() {
        compose.setContent {
            OttoTheme { CallPhotoButton(onChosen = {}, onTrouble = { troubles += it }) }
        }
        compose.onNodeWithText("Photo").performClick()
        compose.onNodeWithText("Take a photo").performClick()
        compose.waitForIdle()
    }

    private fun answer(granted: Boolean) {
        val asked = shadowOf(compose.activity).lastRequestedPermission
        assertEquals(listOf(Manifest.permission.CAMERA), asked.requestedPermissions.toList())
        if (granted) shadowOf(app).grantPermissions(Manifest.permission.CAMERA)
        compose.runOnUiThread {
            compose.activity.onRequestPermissionsResult(
                asked.requestCode,
                asked.requestedPermissions,
                intArrayOf(if (granted) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED),
            )
        }
        compose.waitForIdle()
    }

    private val opened = mutableListOf<String?>()

    private fun cameraOpened(): Boolean {
        opened += generateSequence { shadowOf(compose.activity).nextStartedActivityForResult }.map { it.intent.action }
        return MediaStore.ACTION_IMAGE_CAPTURE in opened
    }

    @Test
    fun aPhoneThatAllowsTheCameraOpensItAtOnce() {
        shadowOf(app).grantPermissions(Manifest.permission.CAMERA)
        takeAPhoto()
        assertNull(shadowOf(compose.activity).lastRequestedPermission)
        assertTrue(cameraOpened())
    }

    @Test
    fun theFirstPhotoAsksForTheCameraThenOpensIt() {
        takeAPhoto()
        assertFalse(cameraOpened())
        answer(granted = true)
        assertTrue(cameraOpened())
        assertEquals(emptyList(), troubles)
    }

    @Test
    fun aRefusedCameraSaysSoAndOpensNothing() {
        takeAPhoto()
        answer(granted = false)
        assertFalse(cameraOpened())
        assertEquals(listOf(PhotoTrouble.CameraRefused), troubles)
    }
}
