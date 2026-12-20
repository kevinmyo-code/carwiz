package app.otto.obd

import app.otto.model.Vin

private val BMW_CAR_MAKERS = setOf("WBA", "WBS", "WBX", "WBY", "WB5", "4US", "5UM", "5UX", "5YM", "3MW", "3MF", "WAP")

internal val Vin.builtByBmw: Boolean get() = value.take(3) in BMW_CAR_MAKERS
