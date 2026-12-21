package app.otto.ios

import app.otto.cartools.BluetoothAccess
import app.otto.cartools.BluetoothAsk
import app.otto.cartools.BluetoothRequest
import app.otto.cartools.bluetoothAccess
import app.otto.garage.RadioAnswer
import app.otto.garage.RadioPermission
import app.otto.voice.CurrentCall
import app.otto.voice.SetupRetry
import app.otto.voice.VoiceLog
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

internal class CallBluetooth(
    private val radio: CoreBluetoothRadio,
    private val notifications: NotificationPrompt,
    private val request: BluetoothRequest,
    private val setup: SetupRetry,
    private val current: CurrentCall,
    private val shown: Flow<Boolean>,
    private val log: VoiceLog,
) {
    suspend fun run(): Unit = coroutineScope {
        launch { prompts() }
        launch { shown.collect { if (it) allowedInSettings() } }
    }

    private suspend fun prompts() {
        request.ask.collect { ask ->
            if (ask != BluetoothAsk.Prompt) return@collect
            request.prompted()
            log.write("bluetooth permission prompt shown")
            val permission = when (val answer = radio.ask()) {
                is RadioAnswer.Given -> answer.permission
                is RadioAnswer.Unanswered -> return@collect unanswered(answer)
            }
            val access = bluetoothAccess(permission)
            log.write("bluetooth permission: $access")
            request.answered(access)
            if (access == BluetoothAccess.Allowed) allowed() else setup.refused()
        }
    }

    private fun allowedInSettings() {
        if (request.ask.value != BluetoothAsk.InSettings || radio.permission() != RadioPermission.Allowed) return
        log.write("bluetooth allowed in the app settings")
        request.answered(BluetoothAccess.Allowed)
        allowed()
    }

    private fun allowed() {
        notifications.ask()
        setup.allowed()
        current.call.value?.bluetoothAllowed()
    }

    private fun unanswered(answer: RadioAnswer.Unanswered) {
        log.write("bluetooth permission prompt unanswered after ${answer.waited}")
        request.unanswered()
        setup.refused()
    }
}
