package app.otto.ios

import app.otto.garage.RadioPermission
import app.otto.graph.OttoGraph
import app.otto.voice.GuestReason
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class PhoneCarCheck internal constructor(graph: OttoGraph, private val scope: CoroutineScope, private val radio: CoreBluetoothRadio, private val notifications: NotificationPrompt) {
    private val checker = graph.carChecker
    private val calling = graph.currentCall.calling
    private val units = graph.units

    fun watch(onChange: (CarCheckView) -> Unit): CallWatch = CallWatch(
        scope.launch {
            combine(checker.state, calling) { _, callLive -> callLive }.collect { callLive -> onChange(carCheckView(checker.state.value, callLive, units())) }
        },
    )

    fun type(text: String) = checker.type(text)

    fun pick(reason: GuestReason) = checker.pick(reason)

    fun lookUp() = checker.lookUp()

    fun lookUpAgain() = checker.lookUpAgain()

    fun fixVin() = checker.fixVin()

    fun keepVin() = checker.keepVin()

    fun askReportsAgain() = checker.askModelAgain()

    fun startOver() = checker.startOver()

    fun closeNotice() = checker.closeNotice()

    fun read() {
        scope.launch {
            if (radio.permission() == RadioPermission.NotAsked) radio.ask()
            notifications.ask()
            checker.read()
        }
    }
}
