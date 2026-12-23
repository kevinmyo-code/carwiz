package app.otto.ui

import androidx.annotation.StringRes
import app.otto.R
import app.otto.garage.model3d.Car3dTrouble

@get:StringRes
val Car3dTrouble.text: Int
    get() = when (this) {
        Car3dTrouble.NotA3dCar -> R.string.car_3d_not_a_car
        Car3dTrouble.TooBig -> R.string.car_3d_too_big
        Car3dTrouble.Damaged -> R.string.car_3d_damaged
        Car3dTrouble.NotCopied -> R.string.car_3d_not_copied
        Car3dTrouble.NoFilesApp -> R.string.car_3d_no_app
    }
