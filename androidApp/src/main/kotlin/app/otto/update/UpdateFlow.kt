package app.otto.update

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult
import androidx.lifecycle.lifecycleScope
import app.otto.voice.VoiceLog
import com.google.android.play.core.install.model.ActivityResult
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class UpdateFlow(private val activity: ComponentActivity, private val store: () -> PlayStore, private val log: () -> VoiceLog) {
    private val launcher = activity.registerForActivityResult(StartIntentSenderForResult()) { result ->
        if (result.resultCode == ActivityResult.RESULT_IN_APP_UPDATE_FAILED) openPlayListing("Play's update screen failed")
    }

    private var starting: Job? = null

    fun start() {
        if (starting?.isActive == true) return
        starting = activity.lifecycleScope.launch {
            val started = try {
                store().startUpdate(launcher)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log().write("app_update not started: ${e::class.simpleName} ${e.message}")
                false
            }
            if (!started) openPlayListing("Play offers no update screen")
        }
    }

    private fun openPlayListing(why: String) {
        log().write("app_update opens the Play listing: $why")
        try {
            activity.startActivity(listing("market://details?id="))
        } catch (noPlayStore: ActivityNotFoundException) {
            log().write("app_update found no Play Store app: ${noPlayStore.message}")
            activity.startActivity(listing("https://play.google.com/store/apps/details?id="))
        }
    }

    private fun listing(address: String) = Intent(Intent.ACTION_VIEW, Uri.parse(address + activity.packageName))
}
