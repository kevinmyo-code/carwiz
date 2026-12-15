package app.otto.ui

import app.otto.garage.AdapterRadio
import app.otto.garage.CarWatch
import app.otto.garage.Connection
import app.otto.garage.GarageStore
import app.otto.garage.NearbyAdapter
import app.otto.garage.RadioReadiness
import app.otto.garage.SavedGarage
import app.otto.garage.SavedHold
import app.otto.garage.SetAside
import app.otto.garage.TextFile
import app.otto.model.CarId
import app.otto.obd.ByteLink
import app.otto.voice.CallMemory
import app.otto.voice.demo.NoCallMemory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class GarageViewModelTest {
    private val main = StandardTestDispatcher()
    private val gti = CarId("gti")
    private val saved = SavedGarage(GarageStore(Text(), SetAside { }))
    private var forgets = true
    private val forgotten = mutableListOf<CarId>()
    private val memory = object : CallMemory by NoCallMemory {
        override suspend fun forgetCar(car: CarId): Boolean = forgets.also { forgotten += car }
    }

    @BeforeTest
    fun useTestMain() = Dispatchers.setMain(main)

    @AfterTest
    fun resetMainDispatcher() = Dispatchers.resetMain()

    private suspend fun TestScope.viewModelWithTheGti(): GarageViewModel {
        saved.update { it.add(gti, "GTI") }
        val watch = CarWatch(
            backgroundScope, NoRadio, saved, SavedHold(Text()), MutableStateFlow(true), appShown = flowOf(false), callUp = flowOf(false),
            now = { Instant.DISTANT_PAST }, time = testScheduler.timeSource, newId = { CarId("new") }, decoder = { error("no VIN is decoded here") },
        )
        return GarageViewModel(saved, watch, memory).also { runCurrent() }
    }

    @Test
    fun deletingACarForgetsWhatOttoLearnedAboutItAndShowsNoNotice() = runTest(main) {
        val viewModel = viewModelWithTheGti()
        viewModel.delete(gti)
        runCurrent()
        assertEquals(listOf(gti), forgotten)
        assertNull(saved.garage.value?.car(gti))
        assertNull(viewModel.memoryNotForgotten.value)
    }

    @Test
    fun aCarWhoseMemoriesCannotBeForgottenIsStillDeletedAndSaysSo() = runTest(main) {
        forgets = false
        val viewModel = viewModelWithTheGti()
        viewModel.delete(gti)
        runCurrent()
        assertNull(saved.garage.value?.car(gti))
        val shown = assertNotNull(viewModel.memoryNotForgotten.value)
        viewModel.memoryNoticeGone(shown)
        assertNull(viewModel.memoryNotForgotten.value)
    }

    private class Text(var text: String? = null) : TextFile {
        override suspend fun read(): String? = text

        override suspend fun write(text: String) {
            this.text = text
        }
    }

    private object NoRadio : AdapterRadio {
        override fun readiness(): RadioReadiness = RadioReadiness.Ready

        override fun sightings(): Flow<NearbyAdapter> = emptyFlow()

        override suspend fun <T> connect(adapter: NearbyAdapter, use: suspend (ByteLink) -> T): Connection<T> = error("nothing connects here")
    }
}
