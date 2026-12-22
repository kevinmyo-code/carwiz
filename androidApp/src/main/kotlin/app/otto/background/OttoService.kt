package app.otto.background

import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.ServiceCompat
import app.otto.obd.LogTopic
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

class OttoService : Service() {
    private val scope = MainScope()
    private val controls by lazy { (application as BackgroundHost).background }
    private var shown: BackgroundWork? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createBackgroundChannel()
        scope.launch { combine(controls.workOnceKnown.filterNotNull(), controls.gate.appShown) { work, _ -> work }.collect(::show) }
        scope.launch { CarWakeLock(this@OttoService, controls.log).holdWhile(controls.keepsPhoneAwake) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) controls.log.write(LogTopic.Ble, "background service started again by Android")
        when (NotificationAction.entries.firstOrNull { it.id == intent?.action }) {
            NotificationAction.HangUp -> {
                controls.log.write(LogTopic.Voice, "hang up from the notification")
                controls.hangUp()
            }
            NotificationAction.Disconnect -> {
                controls.log.write(LogTopic.Ble, "disconnect from the notification")
                controls.disconnect()
            }
            null -> Unit
        }
        controls.workOnceKnown.value?.let(::show)
        return START_STICKY
    }

    override fun onTimeout(startId: Int) {
        stop(shown ?: BackgroundWork.None, "background service ran out of its short-service time")
    }

    override fun onDestroy() {
        controls.gate.serviceShows(null)
        scope.cancel()
        super.onDestroy()
    }

    private fun show(work: BackgroundWork) {
        if (!work.needsServiceWhile(controls.gate.appIsShown)) return stop(work, "background service stopped")
        if (work == shown) return
        val started = controls.refusal.tryTwice(work, "background service") {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, backgroundNotification(work), work.serviceTypes)
        }
        if (!started) return stop(work, "background service gave up after a refusal")
        shown = work
        controls.gate.serviceShows(work)
        controls.log.write(work, "background service shows call=${work.call} adapter=${work.watching?.adapter} connected=${work.watching?.connected}")
    }

    private fun stop(work: BackgroundWork, why: String) {
        controls.log.write(work, why)
        shown = null
        controls.gate.serviceShows(null)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private companion object {
        const val NOTIFICATION_ID = 52
    }
}
