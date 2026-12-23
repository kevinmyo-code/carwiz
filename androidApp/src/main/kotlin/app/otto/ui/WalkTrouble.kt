package app.otto.ui

import androidx.annotation.StringRes
import app.otto.R

enum class WalkTrouble(@StringRes val text: Int) {
    NoSensors(R.string.walk_no_sensors),
    CameraRefused(R.string.walk_camera_refused),
    CameraFailed(R.string.walk_camera_failed),
    NoRoom(R.string.walk_no_room),
    NotDeleted(R.string.walk_not_deleted),
}
