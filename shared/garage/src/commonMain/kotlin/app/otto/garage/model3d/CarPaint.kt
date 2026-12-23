package app.otto.garage.model3d

import app.otto.garage.Garage
import app.otto.garage.changeCar
import app.otto.model.CarId

enum class CarPaint(val hex: String) {
    Black("#0b0c0e"),
    White("#e9e9e4"),
    Silver("#a9adb0"),
    DeepRed("#7d0f16"),
    DarkBlue("#14284f"),
    ForestGreen("#173a2b"),
    Orange("#c9501a"),
    ;

    companion object {
        val UntilPicked = Black

        fun named(name: String): CarPaint? = entries.firstOrNull { it.name == name }
    }
}

fun Garage.paint(car: CarId, paint: CarPaint): Garage = changeCar(car) { it.copy(paint = paint) }

fun Garage.showPhotoInstead(car: CarId, instead: Boolean): Garage = changeCar(car) { it.copy(photoInstead = instead) }
