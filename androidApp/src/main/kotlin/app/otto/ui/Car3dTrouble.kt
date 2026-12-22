package app.otto.ui

import androidx.annotation.StringRes
import app.otto.R

enum class Car3dTrouble(@StringRes val text: Int) {
    NotA3dCar(R.string.car_3d_not_a_car),
    TooBig(R.string.car_3d_too_big),
    Damaged(R.string.car_3d_damaged),
    NotCopied(R.string.car_3d_not_copied),
    NoFilesApp(R.string.car_3d_no_app),
}
