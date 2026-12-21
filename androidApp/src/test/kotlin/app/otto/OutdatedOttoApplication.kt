package app.otto

import app.otto.backend.WantedBuilds
import app.otto.backend.WantedBuildsSource
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.testing.FakeAppUpdateManager

class OutdatedOttoApplication : TestOttoApplication() {
    val play: FakeAppUpdateManager by lazy { FakeAppUpdateManager(this).apply { setUpdateAvailable(NEWER_BUILD) } }

    var wanted = WantedBuilds(minimum = NEWER_BUILD, recommended = null, storeUrl = null)

    override val wantedBuilds: WantedBuildsSource get() = WantedBuildsSource { wanted }

    override val playUpdates: AppUpdateManager get() = play

    companion object {
        const val NEWER_BUILD = BuildConfig.VERSION_CODE + 1
    }
}
