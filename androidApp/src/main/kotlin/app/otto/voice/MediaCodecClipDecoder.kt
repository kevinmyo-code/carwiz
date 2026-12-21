package app.otto.voice

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaDataSource
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

class MediaCodecClipDecoder(private val read: (String) -> ByteArray) : ClipDecoder {
    override fun decode(file: String): DecodedClip = try {
        extract(file)
    } catch (e: IOException) {
        throw IllegalStateException("$file is unreadable: ${e.message}", e)
    } catch (e: IllegalArgumentException) {
        throw IllegalStateException("$file is unreadable: ${e.message}", e)
    }

    private fun extract(file: String): DecodedClip {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(BytesSource(read(file)))
            check(extractor.trackCount == 1) { "$file holds ${extractor.trackCount} tracks, not one" }
            val format = extractor.getTrackFormat(0)
            extractor.selectTrack(0)
            val codec = MediaCodec.createDecoderByType(checkNotNull(format.getString(MediaFormat.KEY_MIME)) { "$file names no audio type" })
            try {
                codec.configure(format, null, null, 0)
                codec.start()
                return Decoding(file, extractor, codec).run()
            } finally {
                codec.release()
            }
        } finally {
            extractor.release()
        }
    }

    private class Decoding(private val file: String, private val extractor: MediaExtractor, private val codec: MediaCodec) {
        private val out = ByteArrayOutputStream()
        private val info = MediaCodec.BufferInfo()
        private var inputDone = false

        fun run(): DecodedClip {
            while (true) {
                if (!inputDone) feed()
                val index = codec.dequeueOutputBuffer(info, WAIT_US)
                if (index < 0) continue
                val buffer = checkNotNull(codec.getOutputBuffer(index))
                val bytes = ByteArray(info.size)
                buffer.position(info.offset)
                buffer.get(bytes)
                out.write(bytes)
                codec.releaseOutputBuffer(index, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return codec.outputFormat.let { DecodedClip(mono(out.toByteArray(), channels(it)), it.getInteger(MediaFormat.KEY_SAMPLE_RATE)) }
            }
        }

        private fun feed() {
            val index = codec.dequeueInputBuffer(WAIT_US)
            if (index < 0) return
            val read = extractor.readSampleData(checkNotNull(codec.getInputBuffer(index)), 0)
            if (read < 0) {
                codec.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                inputDone = true
            } else {
                codec.queueInputBuffer(index, 0, read, extractor.sampleTime, 0)
                extractor.advance()
            }
        }

        private fun channels(format: MediaFormat): Int {
            if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                val encoding = format.getInteger(MediaFormat.KEY_PCM_ENCODING)
                check(encoding == AudioFormat.ENCODING_PCM_16BIT) { "$file decodes to PCM encoding $encoding, not 16-bit" }
            }
            return format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        }

        private fun mono(bytes: ByteArray, channels: Int): ShortArray {
            val samples = ByteBuffer.wrap(bytes).order(ByteOrder.nativeOrder()).asShortBuffer()
            return ShortArray(samples.remaining() / channels) { frame ->
                (0 until channels).sumOf { samples.get(frame * channels + it).toInt() }.div(channels).toShort()
            }
        }
    }

    private class BytesSource(private val bytes: ByteArray) : MediaDataSource() {
        override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
            if (position >= bytes.size) return END
            val count = minOf(size, bytes.size - position.toInt())
            bytes.copyInto(buffer, offset, position.toInt(), position.toInt() + count)
            return count
        }

        override fun getSize(): Long = bytes.size.toLong()

        override fun close() = Unit
    }

    private companion object {
        const val WAIT_US = 10_000L
        const val END = -1
    }
}
