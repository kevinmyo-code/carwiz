package app.otto.ios

import app.otto.cartools.BluetoothAccess
import app.otto.cartools.BluetoothAsk
import app.otto.cartools.BluetoothRequest
import app.otto.cartools.bluetoothAccess
import app.otto.voice.CurrentCall
import app.otto.voice.SetupRetry
import app.otto.voice.VoiceLog

internal class CallBluetooth(
    private val radio: CoreBluetoothRadio,
    private val request: BluetoothRequest,
    private val setup: SetupRetry,
    private val current: CurrentCall,
    private val log: VoiceLog,
) {
    fun newCall() {
        request.newCall()
        setup.newCall()
    }

    suspend fun run() {
        request.ask.collect { ask ->
            if (ask != BluetoothAsk.Prompt) return@collect
            request.prompted()
            log.write("bluetooth permission prompt shown")
            val access = bluetoothAccess(radio.ask())
            log.write("bluetooth permission: $access")
            request.answered(access)
            if (access != BluetoothAccess.Allowed) return@collect setup.refused()
            setup.allowed()
            current.call.value?.bluetoothAllowed()
        }
    }
}
