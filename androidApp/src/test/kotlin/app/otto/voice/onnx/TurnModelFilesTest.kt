package app.otto.voice.onnx

import app.otto.voice.turn.TurnModels
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals

class TurnModelFilesTest {
    private fun sha256(path: String) = MessageDigest.getInstance("SHA-256").digest(TurnGolden.asset(path)).joinToString("") { "%02x".format(it) }

    @Test
    fun theBundledModelsAreTheUpstreamReleasesTheGoldensWereMadeWith() {
        assertEquals("1a153a22f4509e292a94e67d6f9b85e8deb25b4988682b7e174c65279d8788e3", sha256(TurnModels.SILERO))
        assertEquals("2bb026316b14a660486a75b1733cd3fbab8c2fd0314dc9af7be49f8cca967e4f", sha256(TurnModels.SMART_TURN))
        assertEquals("a59a5b627190e7bf52a46dd25026ec8d4d0b01e1b0146643bb39161808c0619e", sha256(TurnModels.TURN_ONE))
    }
}
