package app.otto

import app.otto.garage.AdapterRadio
import app.otto.garage.VinDecode
import app.otto.garage.VinDecoder
import app.otto.sims.SimCar
import app.otto.sims.SimGauges
import app.otto.sims.SimPlug
import app.otto.sims.SimRadio

class SimCarApplication : TestOttoApplication() {
    override val radio: AdapterRadio by lazy { SimRadio(SimCar("2T1BURHE0JC000001", stored = emptyList()), SimGauges(emptyMap()), guest = null, SimPlug.InUsersCar) }

    override val vinDecoder: VinDecoder get() = VinDecoder { VinDecode.UnknownVin }
}
