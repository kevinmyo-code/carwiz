package app.otto.crash

import com.google.firebase.crashlytics.FirebaseCrashlytics

fun interface CrashCollection {
    fun collect(on: Boolean)
}

object FirebaseCrashCollection : CrashCollection {
    override fun collect(on: Boolean) {
        val crashlytics = FirebaseCrashlytics.getInstance()
        crashlytics.isCrashlyticsCollectionEnabled = on
        if (!on) crashlytics.deleteUnsentReports()
    }
}
