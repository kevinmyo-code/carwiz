package app.otto.garage

internal enum class CarRead { SameCar, AnotherCar }

internal class CodeBaselines {
    private val byCar = mutableMapOf<LinkedCar, CodeRule>()
    private var last: HeardCar? = null

    var current = CodeRule()
        private set

    fun follow(heard: HeardCar): CarRead {
        val another = last?.let { it.link != heard.link && it.car != heard.car } == true
        if (another) current = byCar[heard.car] ?: CodeRule()
        byCar[heard.car] = current
        last = heard
        return if (another) CarRead.AnotherCar else CarRead.SameCar
    }
}
