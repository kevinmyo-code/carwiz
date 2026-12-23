package app.otto.ui

import androidx.annotation.StringRes
import app.otto.R
import app.otto.garage.walk.WalkTrouble

@get:StringRes
val WalkTrouble.text: Int
    get() = when (this) {
        WalkTrouble.NoSensors -> R.string.walk_no_sensors
        WalkTrouble.CameraRefused -> R.string.walk_camera_refused
        WalkTrouble.CameraFailed -> R.string.walk_camera_failed
        WalkTrouble.NoRoom -> R.string.walk_no_room
        WalkTrouble.NotDeleted -> R.string.walk_not_deleted
    }
