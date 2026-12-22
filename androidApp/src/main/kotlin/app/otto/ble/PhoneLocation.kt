package app.otto.ble

import android.content.Context
import android.location.LocationManager
import android.os.Build
import androidx.core.location.LocationManagerCompat

internal fun Context.locationHidesBluetooth(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S && getSystemService(LocationManager::class.java)?.let(LocationManagerCompat::isLocationEnabled) != true
