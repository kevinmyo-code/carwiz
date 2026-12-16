package app.otto.cartools

import app.otto.garage.GarageStore
import app.otto.garage.SavedGarage
import app.otto.garage.SelectedCar
import app.otto.garage.TextFile
import app.otto.model.CarId
import app.otto.voice.CarPick
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class GarageCarChoiceTest {
    private val civic = CarId("civic")
    private val file = object : TextFile {
        var text: String? = null

        override suspend fun read() = text

        override suspend fun write(text: String) {
            this.text = text
        }
    }
    private val garage = SavedGarage(GarageStore(file, setAside = {}))
    private val choice = GarageCarChoice(garage)

    @Test
    fun theCallsChoiceIsTheGaragesSelection() = runTest {
        garage.update { it.add(civic, "Civic") }
        assertEquals(CarPick.OwnCar, choice.current())
        garage.update { it.selectAnotherCar() }
        assertEquals(CarPick.AnotherCar, choice.current())
    }

    @Test
    fun choosingAnotherCarAndBackMovesTheGaragesSelectionAndLeavesTheFileAsItWas() = runTest {
        garage.update { it.add(civic, "Civic") }
        val before = file.text
        choice.choose(CarPick.AnotherCar)
        assertEquals(SelectedCar.AnotherCar(returnsTo = civic), garage.load().selected)
        choice.choose(CarPick.OwnCar)
        assertEquals(SelectedCar.Own(civic), garage.load().selected)
        assertEquals(before, file.text)
    }
}
