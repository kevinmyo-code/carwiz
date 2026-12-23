package app.otto.voice.turn

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest

class TurnModelsTest {
    private val scope = CoroutineScope(SupervisorJob())

    private class MissingModel(path: String) : Exception(path)

    private class Opened(val path: String, val threads: Int) : SileroModel, SmartTurnModel, TurnOneModel {
        override fun run(audio: FloatArray, state: FloatArray) = SileroStep(0f, state)

        override fun finished(features: FloatArray) = 0f

        override fun step(audio: FloatArray, state: List<FloatArray>) = TurnOneStep(FloatArray(TurnOneModel.FRAMES), state)
    }

    private fun models(missing: String? = null, onTurnOne: () -> Unit = {}) = TurnModels(
        object : TurnModelLoader {
            override fun silero(path: String, threads: Int) = open(path, threads)

            override fun smartTurn(path: String, threads: Int) = open(path, threads)

            override fun turnOne(path: String, threads: Int): TurnOneModel {
                onTurnOne()
                return open(path, threads)
            }

            private fun open(path: String, threads: Int): Opened {
                if (path == missing) throw MissingModel(path)
                return Opened(path, threads)
            }
        },
        scope,
    )

    @AfterTest
    fun stopLoading() = scope.cancel()

    @Test
    fun eachModelOpensFromItsOwnFileWithItsOwnThreads() = runTest {
        val models = models()
        val smartTurn = models.smartTurn.await() as Opened
        val silero = models.silero.await() as Opened
        val turnOne = models.turnOne.await() as Opened
        assertEquals(TurnModels.SMART_TURN to TurnModels.SMART_TURN_THREADS, smartTurn.path to smartTurn.threads)
        assertEquals(TurnModels.SILERO to TurnModels.SILERO_THREADS, silero.path to silero.threads)
        assertEquals(TurnModels.TURN_ONE to TurnModels.TURN_ONE_THREADS, turnOne.path to turnOne.threads)
    }

    @Test
    fun aMissingTurnEndModelFailsTheVoiceActivityModelToo() = runTest {
        assertFailsWith<MissingModel> { models(TurnModels.SMART_TURN).silero.await() }
    }

    @Test
    fun aMissingVoiceActivityModelFailsLoudly() = runTest {
        assertFailsWith<MissingModel> { models(TurnModels.SILERO).silero.await() }
    }

    @Test
    fun aMissingListenerLeavesTheOtherTwoWorking() = runTest {
        val models = models(TurnModels.TURN_ONE)
        assertFailsWith<MissingModel> { models.turnOne.await() }
        assertEquals(TurnModels.SMART_TURN, (models.smartTurn.await() as Opened).path)
        assertEquals(TurnModels.SILERO, (models.silero.await() as Opened).path)
    }

    @Test
    fun theListenerLoadsOnlyOnceTheOtherTwoAreReady() = runTest {
        val built = CompletableDeferred<TurnModels>()
        var othersReady = false
        val models = models(onTurnOne = { othersReady = runBlocking { built.await() }.silero.isCompleted })
        built.complete(models)
        models.turnOne.await()
        assertTrue(othersReady)
    }
}
