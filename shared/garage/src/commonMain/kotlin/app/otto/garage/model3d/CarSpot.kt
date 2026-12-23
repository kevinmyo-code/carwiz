package app.otto.garage.model3d

import app.otto.garage.CarPart

enum class CarSpot(val id: String, val part: CarPart) {
    FrontLeft("front-left", CarPart.Tire),
    FrontRight("front-right", CarPart.Tire),
    RearLeft("rear-left", CarPart.Tire),
    RearRight("rear-right", CarPart.Tire),
    Hood("hood", CarPart.Hood),
    Windshield("windshield", CarPart.Windshield),
    HeadlightLeft("headlight-left", CarPart.Headlight),
    HeadlightRight("headlight-right", CarPart.Headlight),
    TailLeft("tail-left", CarPart.TailLight),
    TailRight("tail-right", CarPart.TailLight),
    ;

    companion object {
        fun of(id: String): CarSpot? = entries.firstOrNull { it.id == id }
    }
}
