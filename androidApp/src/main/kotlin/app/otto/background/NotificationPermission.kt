package app.otto.background

import android.Manifest
import android.annotation.SuppressLint
import android.os.Build

@SuppressLint("InlinedApi")
fun notificationPermissions(sdk: Int = Build.VERSION.SDK_INT): List<String> =
    if (sdk >= Build.VERSION_CODES.TIRAMISU) listOf(Manifest.permission.POST_NOTIFICATIONS) else emptyList()
