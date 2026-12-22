package app.otto.car3d

import androidx.annotation.StringRes
import app.otto.R
import app.otto.garage.CarPart

enum class CarSpot(val id: String, val part: CarPart, @StringRes val label: Int) {
    FrontLeft("front-left", CarPart.Tire, R.string.car_3d_front_left),
    FrontRight("front-right", CarPart.Tire, R.string.car_3d_front_right),
    RearLeft("rear-left", CarPart.Tire, R.string.car_3d_rear_left),
    RearRight("rear-right", CarPart.Tire, R.string.car_3d_rear_right),
    Hood("hood", CarPart.Hood, R.string.car_3d_hood),
    Windshield("windshield", CarPart.Windshield, R.string.car_3d_windshield),
    HeadlightLeft("headlight-left", CarPart.Headlight, R.string.car_3d_headlight_left),
    HeadlightRight("headlight-right", CarPart.Headlight, R.string.car_3d_headlight_right),
    TailLeft("tail-left", CarPart.TailLight, R.string.car_3d_tail_left),
    TailRight("tail-right", CarPart.TailLight, R.string.car_3d_tail_right),
    ;

    companion object {
        fun of(id: String): CarSpot? = entries.firstOrNull { it.id == id }
    }
}
