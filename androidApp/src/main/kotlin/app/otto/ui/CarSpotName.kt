package app.otto.ui

import androidx.annotation.StringRes
import app.otto.R
import app.otto.garage.model3d.CarSpot

@get:StringRes
val CarSpot.label: Int
    get() = when (this) {
        CarSpot.FrontLeft -> R.string.car_3d_front_left
        CarSpot.FrontRight -> R.string.car_3d_front_right
        CarSpot.RearLeft -> R.string.car_3d_rear_left
        CarSpot.RearRight -> R.string.car_3d_rear_right
        CarSpot.Hood -> R.string.car_3d_hood
        CarSpot.Windshield -> R.string.car_3d_windshield
        CarSpot.HeadlightLeft -> R.string.car_3d_headlight_left
        CarSpot.HeadlightRight -> R.string.car_3d_headlight_right
        CarSpot.TailLeft -> R.string.car_3d_tail_left
        CarSpot.TailRight -> R.string.car_3d_tail_right
    }
