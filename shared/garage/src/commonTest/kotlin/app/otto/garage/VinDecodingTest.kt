package app.otto.garage

import app.otto.model.Build
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Plant
import app.otto.model.Vin
import app.otto.obd.DebugLog
import app.otto.sync.Arriving
import app.otto.sync.PartsChange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class VinDecodingTest {
    private val corolla = VinDecode.Decoded(CarDetails("TOYOTA", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Gasoline), warnings = emptySet())
    private val partial = VinDecode.Decoded(CarDetails("TOYOTA", "Corolla", 2018, engine = null, fuel = null), warnings = emptySet())
    private val asked = mutableListOf<Vin>()
    private val answers = mutableMapOf<Vin, VinDecode>()
    private val decoder = VinDecoder { vin -> asked += vin; answers.getValue(vin) }
    private val file = MemoryFile()
    private val saved = SavedGarage(GarageStore(file, KeptCopies()))

    private fun TestScope.start() = backgroundScope.launch { VinDecoding(saved, decoder).run() }.also { runCurrent() }

    private fun car(id: String): SavedCar = saved.garage.value!!.car(CarId(id))!!

    @Test
    fun aDecodedCarIsLoggedByIdWithoutItsDetails() = runTest {
        val lines = mutableListOf<String>()
        answers[corollaVin] = corolla
        backgroundScope.launch { VinDecoding(saved, decoder, DebugLog { _, message -> lines += message }).run() }
        runCurrent()
        saved.update { it.add(CarId("a"), "Mum's Corolla", corollaVin) }
        runCurrent()
        assertEquals(listOf("decoded car a: Decoded"), lines)
    }

    @Test
    fun aTypedVinIsDecodedAndSaved() = runTest {
        answers[corollaVin] = corolla
        start()
        saved.update { it.add(CarId("a"), "Corolla", corollaVin) }
        runCurrent()
        assertEquals(corolla, car("a").decode)
        assertEquals(corolla, GarageStore(file, KeptCopies()).load().garage.car(CarId("a"))?.decode)
    }

    @Test
    fun aVinReadByAScanIsDecoded() = runTest {
        answers[corollaVin] = corolla
        saved.update { it.add(CarId("a"), "Corolla") }
        start()
        saved.update { (it.receive(scan(1_700_000_000, carScan(vin = corollaVin)), FilingTarget.UserPicked(CarId("a"))) as Received.Saved).garage }
        runCurrent()
        assertEquals(corolla, car("a").decode)
    }

    @Test
    fun carsAlreadySavedWithAVinAreDecodedAtStart() = runTest {
        answers[corollaVin] = corolla
        saved.update { it.add(CarId("a"), "Corolla", corollaVin) }
        start()
        assertEquals(corolla, car("a").decode)
    }

    @Test
    fun aCarWithoutAVinIsNotLookedUp() = runTest {
        saved.update { it.add(CarId("a"), "Corolla") }
        start()
        assertEquals(emptyList(), asked)
        assertEquals(null, car("a").decode)
    }

    @Test
    fun aFailedLookupIsSavedAsAFailureAndTriedOncePerRun() = runTest {
        answers[corollaVin] = VinDecode.Failed(LookupProblem.Unreachable)
        saved.update { it.add(CarId("a"), "Corolla", corollaVin) }
        start()
        saved.update { it.rename(CarId("a"), "Corolla again") }
        runCurrent()
        assertEquals(VinDecode.Failed(LookupProblem.Unreachable), car("a").decode)
        assertEquals(listOf(corollaVin), asked)
    }

    @Test
    fun aFailedLookupIsTriedAgainOnTheNextRun() = runTest {
        answers[corollaVin] = VinDecode.Failed(LookupProblem.BadAnswer)
        saved.update { it.add(CarId("a"), "Corolla", corollaVin) }
        val first = start()
        first.cancel()
        answers[corollaVin] = corolla
        start()
        assertEquals(corolla, car("a").decode)
    }

    @Test
    fun aFullDecodeIsNotLookedUpAgain() = runTest {
        answers[corollaVin] = corolla
        saved.update { it.add(CarId("a"), "Corolla", corollaVin) }
        val first = start()
        first.cancel()
        start()
        assertEquals(listOf(corollaVin), asked)
    }

    @Test
    fun anUnknownVinIsLookedUpAgainOnTheNextRunOnly() = runTest {
        answers[corollaVin] = VinDecode.UnknownVin
        saved.update { it.add(CarId("a"), "Corolla", corollaVin) }
        val first = start()
        saved.update { it.rename(CarId("a"), "Corolla again") }
        runCurrent()
        first.cancel()
        answers[corollaVin] = corolla
        start()
        assertEquals(listOf(corollaVin, corollaVin), asked)
        assertEquals(corolla, car("a").decode)
    }

    @Test
    fun aPartialDecodeIsLookedUpAgainOnTheNextRun() = runTest {
        answers[corollaVin] = partial
        saved.update { it.add(CarId("a"), "Corolla", corollaVin) }
        start().cancel()
        answers[corollaVin] = corolla
        start()
        assertEquals(corolla, car("a").decode)
    }

    private val corollaFromJapan = corolla.copy(details = corolla.details.copy(build = Build(plant = Plant("Toyota City", "Aichi", "Japan"))))

    private suspend fun savedByAnOlderVersion() {
        saved.update { it.add(CarId("a"), "Corolla", corollaVin).decoded(CarId("a"), corollaVin, corolla.copy(factoryAsked = false)) }
    }

    @Test
    fun aFullDecodeFromBeforeTheFactoryDetailsIsLookedUpAgainOnceAndThenKept() = runTest {
        savedByAnOlderVersion()
        answers[corollaVin] = corollaFromJapan
        start().cancel()
        assertEquals(corollaFromJapan, car("a").decode)
        start()
        assertEquals(listOf(corollaVin), asked)
    }

    @Test
    fun aFailedLookupKeepsTheOlderDecodeAndIsTriedOnceMoreOnEachRunUntilItSucceeds() = runTest {
        savedByAnOlderVersion()
        listOf(VinDecode.Failed(LookupProblem.Unreachable), VinDecode.UnknownVin).forEach { worse ->
            answers[corollaVin] = worse
            val run = start()
            saved.update { it.rename(CarId("a"), "Corolla after $worse") }
            runCurrent()
            run.cancel()
            assertEquals(corolla.copy(factoryAsked = false), car("a").decode)
        }
        assertEquals(2, asked.size)
        answers[corollaVin] = corolla
        start()
        assertEquals(corolla, car("a").decode)
    }

    @Test
    fun aWorseAnswerOnALaterRunKeepsTheEarlierDecode() = runTest {
        answers[corollaVin] = partial
        saved.update { it.add(CarId("a"), "Corolla", corollaVin) }
        start().cancel()
        answers[corollaVin] = VinDecode.UnknownVin
        start().cancel()
        answers[corollaVin] = VinDecode.Failed(LookupProblem.Unreachable)
        start()
        assertEquals(partial, car("a").decode)
        assertEquals(3, asked.size)
    }

    @Test
    fun aFailedLookupDoesNotReplaceAnUnknownVin() = runTest {
        answers[corollaVin] = VinDecode.UnknownVin
        saved.update { it.add(CarId("a"), "Corolla", corollaVin) }
        start().cancel()
        answers[corollaVin] = VinDecode.Failed(LookupProblem.BadAnswer)
        start()
        assertEquals(VinDecode.UnknownVin, car("a").decode)
    }

    @Test
    fun aCarDeletedDuringTheLookupStaysDeleted() = runTest {
        val answer = CompletableDeferred<VinDecode>()
        val slow = VinDecoder { answer.await() }
        saved.update { it.add(CarId("a"), "Corolla", corollaVin) }
        backgroundScope.launch { VinDecoding(saved, slow).run() }
        runCurrent()
        saved.update { it.delete(CarId("a")) }
        answer.complete(corolla)
        runCurrent()
        assertEquals(emptyList(), saved.garage.value!!.cars)
    }

    @Test
    fun aCarThatSyncPlacedIsDecodedAndDecodedAgainWhenItsVinChanges() = runTest {
        answers[corollaVin] = corolla
        answers[civicVin] = partial
        val synced = SyncedGarage(saved, DebugLog.Off) {}
        suspend fun arrives(vin: Vin) {
            synced.update(Arriving.Nothing) { PartsChange(parts(carKey("a") to """{"vin":"${vin.value}"}""", carKey("a", "name") to """{"name":"Mum's"}"""), emptySet()) { null } }
        }
        start()
        listOf(corollaVin to corolla, civicVin to partial, corollaVin to corolla).forEach { (vin, decode) ->
            arrives(vin)
            runCurrent()
            assertEquals(decode, car("a").decode)
            assertEquals("Mum's", car("a").name)
        }
    }

    @Test
    fun aCarThatComesBackAfterAnEraseIsDecodedAgain() = runTest {
        answers[corollaVin] = corolla
        start()
        repeat(2) {
            saved.erase()
            saved.update { it.add(CarId("a"), "Corolla", corollaVin) }
            runCurrent()
            assertEquals(corolla, car("a").decode)
        }
    }
}
