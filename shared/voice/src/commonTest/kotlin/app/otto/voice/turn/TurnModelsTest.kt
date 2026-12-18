package app.otto.voice.turn

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest

class TurnModelsTest {
    private val scope = CoroutineScope(SupervisorJob())

    private class MissingModel(path: String) : Exception(path)

    private class Opened(val path: String, val threads: Int) : SileroModel, SmartTurnModel {
        override fun run(audio: FloatArray, state: FloatArray) = SileroStep(0f, state)

        override fun finished(features: FloatArray) = 0f
    }

    private fun models(missing: String? = null) = TurnModels(
        object : TurnModelLoader {
            override fun silero(path: String, threads: Int) = open(path, threads)

            override fun smartTurn(path: String, threads: Int) = open(path, threads)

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
        assertEquals(TurnModels.SMART_TURN to TurnModels.SMART_TURN_THREADS, smartTurn.path to smartTurn.threads)
        assertEquals(TurnModels.SILERO to TurnModels.SILERO_THREADS, silero.path to silero.threads)
    }

    @Test
    fun aMissingTurnEndModelFailsTheVoiceActivityModelToo() = runTest {
        assertFailsWith<MissingModel> { models(TurnModels.SMART_TURN).silero.await() }
    }

    @Test
    fun aMissingVoiceActivityModelFailsLoudly() = runTest {
        assertFailsWith<MissingModel> { models(TurnModels.SILERO).silero.await() }
    }
}
