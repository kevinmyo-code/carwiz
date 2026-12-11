package app.otto.voice

import android.app.Activity

enum class MicAccess {
    Allowed,
    AskAgain,
    InSettings,
}

fun Activity.micAccess(): MicAccess = when {
    micAllowed() -> MicAccess.Allowed
    shouldShowRequestPermissionRationale(MIC_PERMISSION) -> MicAccess.AskAgain
    else -> MicAccess.InSettings
}
