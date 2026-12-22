package app.otto

import app.otto.settings.TEST_CODE_SHA256
import app.otto.voice.ClipDecoder
import app.otto.voice.DecodedClip
import app.otto.voice.ReplyAudio
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

open class TestOttoApplication : OttoApplication() {
    override val backendUrl: String? get() = null

    override val trialCodeSha256: String get() = TEST_CODE_SHA256

    override val clipDecoder: ClipDecoder get() = ClipDecoder { DecodedClip(ShortArray(ReplyAudio.SAMPLE_RATE_HZ / 10) { 1 }, ReplyAudio.SAMPLE_RATE_HZ) }

    override val clipWork: CoroutineDispatcher get() = Dispatchers.Unconfined

    override val pastCallsWork: CoroutineDispatcher get() = Dispatchers.Unconfined

    override val memoryWork: CoroutineDispatcher get() = Dispatchers.Unconfined

    override fun keepCrashes() = Unit

    override fun turnModelBytes(path: String): ByteArray = error("Robolectric tests run without the native turn model $path")
}
