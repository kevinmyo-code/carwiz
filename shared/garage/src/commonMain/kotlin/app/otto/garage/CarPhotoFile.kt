package app.otto.garage

import app.otto.model.CarId

const val CAR_PHOTO_FOLDER = "car-photos"

fun carPhotoFileName(car: CarId): String =
    car.value.encodeToByteArray().joinToString("", postfix = ".jpg") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
