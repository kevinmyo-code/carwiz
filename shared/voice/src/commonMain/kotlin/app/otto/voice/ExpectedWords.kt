package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Engine
import kotlin.jvm.JvmInline

@JvmInline
value class ExpectedWords private constructor(val words: List<String>) {
    companion object {
        val None = ExpectedWords(emptyList())

        private val CAR_WORDS = listOf(
            "Otto",
            "OBD",
            "VIN",
            "check engine light",
            "freeze frame",
            "readiness monitors",
            "fuel trim",
            "misfire",
            "catalytic converter",
            "O2 sensor",
            "MAF sensor",
            "MAP sensor",
            "knock sensor",
            "camshaft position sensor",
            "crankshaft position sensor",
            "coolant temperature sensor",
            "EVAP",
            "purge valve",
            "EGR valve",
            "PCV valve",
            "throttle body",
            "ignition coil",
            "spark plugs",
            "fuel injector",
            "thermostat",
            "wastegate",
            "intercooler",
            "serpentine belt",
            "timing chain",
            "TPMS",
            "ABS",
        )

        fun of(words: List<String>): ExpectedWords = ExpectedWords(words.map(String::trim).filter(String::isNotEmpty).distinct())

        fun of(car: CarSnapshot): ExpectedWords = of(names(car.details) + codes(car) + CAR_WORDS)

        private fun names(details: CarDetails): List<String> {
            val engine = details.engine as? Engine.Combustion
            return listOfNotNull(details.make, details.model, engine?.name, engine?.code, details.build.trim, details.build.series)
        }

        private fun codes(car: CarSnapshot): List<String> = when (car) {
            CarSnapshot.NoCar, is CarSnapshot.NotScanned -> emptyList()
            is CarSnapshot.Guest -> car.guest.scan?.codes.orEmpty().map { it.code }
            is CarSnapshot.Scanned -> (car.codes.orEmpty() + car.history.codes.map { it.code }).map { it.code }
        }
    }
}
