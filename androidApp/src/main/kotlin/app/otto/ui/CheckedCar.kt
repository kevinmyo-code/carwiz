package app.otto.ui

import app.otto.garage.ReadEnd
import app.otto.voice.CallCar
import app.otto.voice.check.CarChecker

class CheckedCar(val checker: CarChecker, val callCar: () -> CallCar, val callInstead: (ReadEnd.Looked) -> CallCar)
