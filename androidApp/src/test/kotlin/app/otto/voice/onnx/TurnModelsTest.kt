package app.otto.voice.onnx

import java.io.FileNotFoundException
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

    private data class Opened(val path: String, val threads: Int)

    private fun models(missing: String? = null) = TurnModels({ path, threads ->
        if (path == missing) throw FileNotFoundException(path)
        Opened(path, threads)
    }, scope)

    @AfterTest
    fun stopLoading() = scope.cancel()

    @Test
    fun eachModelOpensFromItsOwnFileWithItsOwnThreads() = runTest {
        val models = models()
        assertEquals(Opened(TurnModels.SMART_TURN, TurnModels.SMART_TURN_THREADS), models.smartTurn.await())
        assertEquals(Opened(TurnModels.SILERO, TurnModels.SILERO_THREADS), models.silero.await())
    }

    @Test
    fun aMissingTurnEndModelFailsTheVoiceActivityModelToo() = runTest {
        assertFailsWith<FileNotFoundException> { models(TurnModels.SMART_TURN).silero.await() }
    }

    @Test
    fun aMissingVoiceActivityModelFailsLoudly() = runTest {
        assertFailsWith<FileNotFoundException> { models(TurnModels.SILERO).silero.await() }
    }
}
