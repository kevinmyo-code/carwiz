package app.otto.ui

import androidx.annotation.StringRes
import app.otto.R

enum class CarPhotoTrouble(@StringRes val text: Int) {
    NotSaved(R.string.car_photo_not_saved),
    NotRemoved(R.string.car_photo_not_removed),
    ModelNotRemoved(R.string.car_3d_not_removed),
    WalkNotRemoved(R.string.walk_not_removed),
    NoPhotoApp(R.string.call_photo_no_app),
    CameraRefused(R.string.call_photo_camera_refused),
}

data class CarPhotoNotice(val trouble: CarPhotoTrouble, val number: Long)
