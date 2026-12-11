package app.otto.voice

import androidx.activity.ComponentActivity
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class MicAccessTest {
    private val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

    @Test
    fun aGrantedMicrophoneIsAllowed() {
        shadowOf(activity.application).grantPermissions(MIC_PERMISSION)
        assertEquals(MicAccess.Allowed, activity.micAccess())
    }

    @Test
    fun aMicrophoneDeniedOnceCanBeAskedForAgain() {
        shadowOf(activity.application).denyPermissions(MIC_PERMISSION)
        shadowOf(activity.packageManager).setShouldShowRequestPermissionRationale(MIC_PERMISSION, true)
        assertEquals(MicAccess.AskAgain, activity.micAccess())
    }

    @Test
    fun aMicrophoneDeniedForGoodIsAllowedOnlyInTheAppSettings() {
        shadowOf(activity.application).denyPermissions(MIC_PERMISSION)
        shadowOf(activity.packageManager).setShouldShowRequestPermissionRationale(MIC_PERMISSION, false)
        assertEquals(MicAccess.InSettings, activity.micAccess())
    }
}
