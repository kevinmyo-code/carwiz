package app.otto.cartools

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet

enum class BluetoothAsk { Nothing, Prompt, Showing, InSettings }

class BluetoothRequest {
    private val asking = MutableStateFlow(BluetoothAsk.Nothing)

    val ask: StateFlow<BluetoothAsk> = asking.asStateFlow()

    fun missing(): BluetoothAsk = asking.updateAndGet {
        when (it) {
            BluetoothAsk.Nothing, BluetoothAsk.Prompt -> BluetoothAsk.Prompt
            BluetoothAsk.Showing, BluetoothAsk.InSettings -> it
        }
    }

    fun prompted() {
        asking.compareAndSet(BluetoothAsk.Prompt, BluetoothAsk.Showing)
    }

    fun unanswered() {
        asking.compareAndSet(BluetoothAsk.Showing, BluetoothAsk.Nothing)
    }

    fun answered(access: BluetoothAccess) {
        asking.value = when (access) {
            BluetoothAccess.InSettings -> BluetoothAsk.InSettings
            BluetoothAccess.Allowed, BluetoothAccess.AskAgain -> BluetoothAsk.Nothing
        }
    }

    fun newCall() {
        asking.value = BluetoothAsk.Nothing
    }
}
