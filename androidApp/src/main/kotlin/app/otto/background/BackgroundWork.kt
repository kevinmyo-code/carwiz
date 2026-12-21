package app.otto.background

import android.annotation.SuppressLint
import android.content.pm.ServiceInfo
import android.os.Build
import app.otto.garage.Garage
import app.otto.garage.LinkState
import app.otto.garage.activeAdapter
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import app.otto.voice.AudioMode
import app.otto.voice.OttoCall
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

data class Watching(val car: String, val adapter: String, val connected: Boolean)

@SuppressLint("InlinedApi")
data class BackgroundWork(val call: AudioMode?, val watching: Watching?) {
    val serviceTypes: Int =
        (if (call?.spoken == true) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0) or
            (if (watching != null) ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE else 0) or
            (if (call?.spoken == false && watching == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE else 0)

    val running: Boolean get() = call != null || watching != null

    private val shortLived: Boolean get() = serviceTypes == ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE

    fun needsServiceWhile(appShown: Boolean): Boolean = running && !(shortLived && appShown)

    val topic: LogTopic get() = if (call != null) LogTopic.Voice else LogTopic.Ble

    companion object {
        val None = BackgroundWork(call = null, watching = null)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
fun backgroundWork(call: Flow<OttoCall?>, link: Flow<LinkState>, garage: Flow<Garage?>): Flow<BackgroundWork> =
    combine(call.flatMapLatest { it?.openMode() ?: flowOf(null) }, link, garage) { mode, link, garage ->
        BackgroundWork(mode, link.activeAdapter?.let { adapter -> Watching(garage?.selectedName() ?: adapter.label, adapter.label, link is LinkState.Connected) })
    }.distinctUntilChanged()

fun DebugLog.write(work: BackgroundWork, message: String) = write(work.topic, message)

private fun OttoCall.openMode(): Flow<AudioMode?> = combine(state, mode) { state, mode -> mode.takeUnless { state.over } }

private fun Garage.selectedName(): String? = ownCar?.let(::car)?.name
