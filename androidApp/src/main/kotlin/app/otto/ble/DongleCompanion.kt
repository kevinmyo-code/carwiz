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
import androidx.annotation.MainThread
import androidx.annotation.RequiresApi
import app.otto.garage.LinkState
import app.otto.garage.heldAdapter
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import java.util.concurrent.Executor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.map

@MainThread
interface DongleCompanion {
    fun ask(address: String, onAsk: (IntentSender) -> Unit, onSkip: () -> Unit)

    fun keepOnly(address: String?)
}

fun dongleCompanion(context: Context, log: DebugLog): DongleCompanion {
    val supported = context.packageManager.hasSystemFeature(PackageManager.FEATURE_COMPANION_DEVICE_SETUP)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !supported) return NoCompanion
    return PresenceWatch(context.getSystemService(CompanionDeviceManager::class.java), context.mainExecutor, log)
}

suspend fun DongleCompanion.keepOnlyTheHeldDongle(link: Flow<LinkState>) =
    link.filterNot { it is LinkState.Lost }.map { it.heldAdapter?.address }.distinctUntilChanged().collect(::keepOnly)

private object NoCompanion : DongleCompanion {
    override fun ask(address: String, onAsk: (IntentSender) -> Unit, onSkip: () -> Unit) = onSkip()

    override fun keepOnly(address: String?) = Unit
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

    override fun keepOnly(address: String?) = letGo { it.dongle != address?.uppercase() }

    private fun request(dongle: String): AssociationRequest {
        val filter = BluetoothLeDeviceFilter.Builder().setScanFilter(ScanFilter.Builder().setDeviceAddress(dongle).build()).build()
        return AssociationRequest.Builder().addDeviceFilter(filter).setSingleDevice(true).build()
    }

    private fun watch(association: AssociationInfo) {
        startObserving(association)
        log.write(LogTopic.Ble, "companion ${association.dongle} watched")
        letGo { it.id != association.id }
    }

    private fun letGo(which: (AssociationInfo) -> Boolean) = manager.myAssociations.filter(which).forEach { association ->
        manager.disassociate(association.id)
        log.write(LogTopic.Ble, "companion ${association.dongle} let go")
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
