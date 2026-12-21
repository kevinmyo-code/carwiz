package app.otto.voice

import app.otto.model.CarId

class FakeAccountCars(var accountNames: Map<CarId, String> = emptyMap(), var fails: Boolean = false) : AccountCars {
    override suspend fun read(): CarNames {
        if (fails) throw IllegalStateException("the garage of $accountNames cannot be read")
        val names = accountNames
        val cars = names.entries.associate { (car, name) -> name to car }
        return object : CarNames {
            override fun onAccount(car: CarId): String = names[car] ?: car.value

            override fun onPhone(name: String): CarId = cars[name] ?: CarId(name)
        }
    }
}
