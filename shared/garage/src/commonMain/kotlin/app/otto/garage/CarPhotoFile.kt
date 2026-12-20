package app.otto.garage

import app.otto.model.CarId

const val CAR_PHOTO_FOLDER = "car-photos"

fun carPhotoFileName(car: CarId): String = "${carFileKey(car)}.jpg"
