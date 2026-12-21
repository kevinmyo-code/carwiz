package app.otto.ble

import android.bluetooth.le.ScanFilter
import android.companion.AssociationInfo
import android.companion.AssociationRequest
import android.companion.BluetoothLeDeviceFilter
import android.companion.CompanionDeviceManager
import android.companion.ObservingDevicePresenceRequest
import android.content.Context
import android.content.IntentSender
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import java.util.concurrent.Executor

fun interface DongleCompanion {
    fun ask(address: String, onAsk: (IntentSender) -> Unit, onSkip: () -> Unit)
}

fun dongleCompanion(context: Context, log: DebugLog): DongleCompanion {
    val supported = context.packageManager.hasSystemFeature(PackageManager.FEATURE_COMPANION_DEVICE_SETUP)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !supported) return DongleCompanion { _, _, onSkip -> onSkip() }
    return PresenceWatch(context.getSystemService(CompanionDeviceManager::class.java), context.mainExecutor, log)
}

@get:RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal val AssociationInfo.dongle: String? get() = deviceMacAddress?.toString()?.uppercase()

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class PresenceWatch(private val manager: CompanionDeviceManager, private val main: Executor, private val log: DebugLog) : DongleCompanion {
    override fun ask(address: String, onAsk: (IntentSender) -> Unit, onSkip: () -> Unit) {
        val dongle = address.uppercase()
        val known = manager.myAssociations.firstOrNull { it.dongle == dongle }
        if (known != null) {
            watch(known)
            return onSkip()
        }
        log.write(LogTopic.Ble, "companion $dongle asked for")
        manager.associate(request(dongle), main, Answer(dongle, onAsk, onSkip))
    }

    private fun request(dongle: String): AssociationRequest {
        val filter = BluetoothLeDeviceFilter.Builder().setScanFilter(ScanFilter.Builder().setDeviceAddress(dongle).build()).build()
        return AssociationRequest.Builder().addDeviceFilter(filter).setSingleDevice(true).build()
    }

    private fun watch(association: AssociationInfo) {
        startObserving(association)
        log.write(LogTopic.Ble, "companion ${association.dongle} watched")
        manager.myAssociations.filter { it.id != association.id }.forEach { other ->
            manager.disassociate(other.id)
            log.write(LogTopic.Ble, "companion ${other.dongle} let go")
        }
    }

    private fun startObserving(association: AssociationInfo) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            manager.startObservingDevicePresence(ObservingDevicePresenceRequest.Builder().setAssociationId(association.id).build())
        } else {
            @Suppress("DEPRECATION")
            manager.startObservingDevicePresence(checkNotNull(association.dongle) { "association ${association.id} has no address" })
        }
    }

    private inner class Answer(private val dongle: String, private val onAsk: (IntentSender) -> Unit, private val onSkip: () -> Unit) : CompanionDeviceManager.Callback() {
        private var asked = false

        override fun onAssociationPending(intentSender: IntentSender) {
            asked = true
            onAsk(intentSender)
        }

        override fun onAssociationCreated(associationInfo: AssociationInfo) = watch(associationInfo)

        override fun onFailure(error: CharSequence?) {
            log.write(LogTopic.Ble, "companion $dongle not made: $error")
            if (!asked) onSkip()
        }
    }
}
