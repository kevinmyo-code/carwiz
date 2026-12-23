package app.otto.voice.check

import app.otto.voice.BmwEngineCodes
import app.otto.voice.CarCode
import app.otto.voice.GuestScan

val GuestScan.foundCodes: List<CarCode>?
    get() {
        val bmw = (bmwCodes as? BmwEngineCodes.Read)?.codes.orEmpty()
        return codes?.plus(bmw) ?: bmw.takeIf { it.isNotEmpty() }
    }

val GuestScan.missesStoredCodes: Boolean get() = !storedCodesRead && foundCodes != null
