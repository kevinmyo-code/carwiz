package app.otto.garage

import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class CarPhotoFileTest {
    @Test
    fun anIdWithPathCharactersStillNamesOneFileInTheFolder() {
        val name = carPhotoFileName(CarId("../garage.json"))
        assertTrue(name.matches(Regex("[0-9a-f]+\\.jpg")), name)
    }

    @Test
    fun twoCarsNeverShareAPhotoFile() {
        assertNotEquals(carPhotoFileName(CarId("a")), carPhotoFileName(CarId("b")))
    }

    @Test
    fun theNameIsStableAcrossRuns() {
        assertEquals("6162.jpg", carPhotoFileName(CarId("ab")))
    }
}
