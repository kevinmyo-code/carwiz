package app.otto.voice.onnx

import java.io.FileNotFoundException
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.runTest

class TurnModelsTest {
    private fun modelsMissing(gone: String) = TurnModels(
        { path -> if (path == gone) throw FileNotFoundException(path) else TurnGolden.asset(path) },
        CoroutineScope(SupervisorJob()),
    )

    @Test
    fun aMissingTurnEndModelFailsTheVoiceActivityModelToo() = runTest {
        assertFailsWith<FileNotFoundException> { modelsMissing(TurnModels.SMART_TURN).silero.await() }
    }

    @Test
    fun aMissingVoiceActivityModelFailsLoudly() = runTest {
        assertFailsWith<FileNotFoundException> { modelsMissing(TurnModels.SILERO).silero.await() }
    }
}
