package app.otto.ui

import androidx.test.core.app.ApplicationProvider
import app.otto.OttoApplication

fun someCar3dKit(): Car3dKit = ApplicationProvider.getApplicationContext<OttoApplication>().run { Car3dKit(car3dShelf, carWalking) { walkGear } }
