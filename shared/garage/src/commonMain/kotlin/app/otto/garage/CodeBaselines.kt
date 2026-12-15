package app.otto.garage

import app.otto.model.Vin

enum class CarRead { SameCar, AnotherCar }

class CodeBaselines {
    private val byVin = mutableMapOf<Vin, CodeRule>()
    private var vin: Vin? = null

    var current = CodeRule()
        private set

    fun follow(read: Vin?): CarRead {
        if (read == null || read == vin) return CarRead.SameCar
        val another = vin != null
        vin = read
        current = byVin.getOrPut(read) { if (another) CodeRule() else current }
        return if (another) CarRead.AnotherCar else CarRead.SameCar
    }
}
