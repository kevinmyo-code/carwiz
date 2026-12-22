package app.otto.log

import android.app.ActivityManager
import android.app.Application
import android.app.ApplicationExitInfo
import androidx.test.core.app.ApplicationProvider
import app.otto.obd.DebugLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowActivityManager.ApplicationExitInfoBuilder

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class PastExitsTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val lines = mutableListOf<String>()
    private val log = DebugLog { topic, message -> lines += "${topic.tag} $message" }

    private fun ended(at: String, reason: Int, why: String) = shadowOf(context.getSystemService(ActivityManager::class.java)).addApplicationExitInfo(
        ApplicationExitInfoBuilder.newBuilder()
            .setTimestamp(Instant.parse(at).toEpochMilliseconds())
            .setReason(reason)
            .setStatus(9)
            .setImportance(ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND_SERVICE)
            .setDescription(why)
            .build(),
    )

    @Test
    fun aStartSaysWhenAndWhyTheLastThreeProcessesEnded() {
        ended("2026-12-22T01:00:00Z", ApplicationExitInfo.REASON_USER_REQUESTED, "remove task")
        ended("2026-12-22T02:00:00Z", ApplicationExitInfo.REASON_SIGNALED, "too many cached")
        ended("2026-12-22T03:00:00Z", ApplicationExitInfo.REASON_LOW_MEMORY, "low memory")
        ended("2026-12-22T04:00:00Z", ApplicationExitInfo.REASON_PACKAGE_UPDATED, "installPackageLI")

        log.writePastExits(context)

        assertEquals(
            listOf(
                "Otto/Garage Otto ended at 2026-12-22T04:00:00Z reason=16 status=9 importance=125 description=installPackageLI",
                "Otto/Garage Otto ended at 2026-12-22T03:00:00Z reason=3 status=9 importance=125 description=low memory",
                "Otto/Garage Otto ended at 2026-12-22T02:00:00Z reason=2 status=9 importance=125 description=too many cached",
            ),
            lines,
        )
    }

    @Test
    fun aFirstStartSaysNothing() {
        log.writePastExits(context)
        assertEquals(emptyList(), lines)
    }
}
