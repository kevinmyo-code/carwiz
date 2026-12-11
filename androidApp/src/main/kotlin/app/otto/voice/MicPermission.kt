package app.otto.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager

const val MIC_PERMISSION = Manifest.permission.RECORD_AUDIO

fun Context.micAllowed(): Boolean = checkSelfPermission(MIC_PERMISSION) == PackageManager.PERMISSION_GRANTED
