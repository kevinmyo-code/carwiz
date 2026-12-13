package app.otto.garage

import app.otto.obd.CarOdometer
import app.otto.obd.DebugLog
import app.otto.obd.LinkClosedException
import app.otto.obd.LogTopic
import app.otto.obd.ReadyAdapter
import app.otto.obd.Reading
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

class CallOdometer(private val save: suspend (CarOdometer) -> Unit, private val log: DebugLog = DebugLog.Off) {
    suspend fun run(callUp: Flow<Boolean>, adapter: Flow<ReadyAdapter?>) {
        callUp.distinctUntilChanged().collectLatest { up ->
            if (!up) return@collectLatest
            var read = false
            adapter.collectLatest { ready -> if (ready != null && !read) read = readUntilDone(ready) }
        }
    }

    private suspend fun readUntilDone(ready: ReadyAdapter): Boolean {
        try {
            while (true) {
                when (val odometer = ready.odometer()) {
                    is Reading.Read -> {
                        log("odometer read for the call: ${odometer.value}")
                        save(odometer.value)
                        return true
                    }
                    is Reading.NotRead -> {
                        log("odometer not read for the call: $odometer, asking again in ${LiveRecorder.ASK_AGAIN_AFTER}")
                        delay(LiveRecorder.ASK_AGAIN_AFTER)
                    }
                }
            }
        } catch (_: LinkClosedException) {
            log("link closed during the odometer read")
            return false
        }
    }

    private fun log(message: String) = log.write(LogTopic.Live, message)
}
