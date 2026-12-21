package app.otto.ios

import app.otto.voice.ClipDecoder
import app.otto.voice.DecodedClip
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.AVFAudio.AVAudioFile
import platform.AVFAudio.AVAudioPCMBuffer
import platform.Foundation.NSError
import platform.Foundation.NSURL

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class AvAudioClipDecoder(private val files: BundleClipFiles) : ClipDecoder {
    override fun decode(file: String): DecodedClip {
        val audio = open(file)
        val format = audio.processingFormat
        val buffer = checkNotNull(AVAudioPCMBuffer(pCMFormat = format, frameCapacity = audio.length.toUInt())) { "no buffer for $file" }
        tried("reading $file") { audio.readIntoBuffer(buffer, it) }
        val channels = format.channelCount.toInt()
        val data = checkNotNull(buffer.floatChannelData) { "$file decoded to no float channels" }
        val pcm = ShortArray(buffer.frameLength.toInt()) { frame ->
            val sum = (0 until channels).sumOf { channel -> checkNotNull(data[channel])[frame].toDouble() }
            (sum / channels * FULL_SCALE).coerceIn(Short.MIN_VALUE.toDouble(), Short.MAX_VALUE.toDouble()).toInt().toShort()
        }
        return DecodedClip(pcm, format.sampleRate.toInt())
    }

    private fun open(file: String): AVAudioFile = memScoped {
        val error = alloc<ObjCObjectVar<NSError?>>()
        val audio = AVAudioFile(forReading = NSURL.fileURLWithPath(files.path(file)), error = error.ptr)
        error.value?.let { throw IllegalStateException("$file is unreadable: ${it.localizedDescription}") }
        audio
    }

    private companion object {
        const val FULL_SCALE = 32_768.0
    }
}
