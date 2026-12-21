package app.otto.update

import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import app.otto.graph.AppStore
import app.otto.graph.UpdatePrompt
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

class PlayStore(private val updates: AppUpdateManager) : AppStore {
    override suspend fun canUpdate(prompt: UpdatePrompt): Boolean = info().updateAvailability() in OBTAINABLE

    suspend fun startUpdate(launcher: ActivityResultLauncher<IntentSenderRequest>): Boolean {
        val info = info()
        return info.canStart() && updates.startUpdateFlowForResult(info, launcher, AppUpdateOptions.defaultOptions(AppUpdateType.IMMEDIATE))
    }

    private fun AppUpdateInfo.canStart(): Boolean = when (updateAvailability()) {
        UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> true
        UpdateAvailability.UPDATE_AVAILABLE -> isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
        else -> false
    }

    private suspend fun info(): AppUpdateInfo = suspendCancellableCoroutine { waiting ->
        updates.appUpdateInfo
            .addOnSuccessListener { waiting.resume(it) }
            .addOnFailureListener { waiting.resumeWithException(it) }
    }

    private companion object {
        val OBTAINABLE = setOf(UpdateAvailability.UPDATE_AVAILABLE, UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS)
    }
}
