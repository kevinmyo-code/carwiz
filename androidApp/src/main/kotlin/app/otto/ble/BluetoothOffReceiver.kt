package app.otto.ble

import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter

internal class BluetoothOffReceiver(private val wentOff: () -> Unit) : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR) in goingOff) wentOff()
    }

    companion object {
        private val goingOff = setOf(BluetoothAdapter.STATE_TURNING_OFF, BluetoothAdapter.STATE_OFF)
        val changes = IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED)
    }
}
