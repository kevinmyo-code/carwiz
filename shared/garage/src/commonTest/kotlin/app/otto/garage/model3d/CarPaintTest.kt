package app.otto.garage.model3d

import app.otto.garage.Garage
import app.otto.garage.GarageStore
import app.otto.garage.KeptCopies
import app.otto.garage.MemoryFile
import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class CarPaintTest {
    private val moose = CarId("moose")
    private val file = MemoryFile()

    private suspend fun afterRestart() = GarageStore(file, KeptCopies()).load()

    @Test
    fun aCarKeepsItsPaintAndItsPictureAfterARestart() = runTest {
        val garage = Garage().add(moose, "Moose").add(CarId("truck"), "Truck")
        GarageStore(file, KeptCopies()).save(garage.paint(moose, CarPaint.ForestGreen).showPhotoInstead(moose, true))
        val cars = afterRestart().garage.cars
        assertEquals(listOf(CarPaint.ForestGreen, null), cars.map { it.paint })
        assertEquals(listOf(true, false), cars.map { it.photoInstead })
    }

    @Test
    fun aPaintThisVersionDoesNotKnowLeavesTheRestOfTheCar() = runTest {
        file.text = """{"cars":[{"id":"moose","name":"Moose","paint":"Plaid","photoInstead":true}]}"""
        val car = afterRestart().garage.cars.single()
        assertEquals("Moose", car.name)
        assertEquals(null, car.paint)
        assertEquals(true, car.photoInstead)
    }
}
