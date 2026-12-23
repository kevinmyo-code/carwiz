package app.otto.ios

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import platform.zlib.Z_DEFAULT_COMPRESSION
import platform.zlib.Z_DEFAULT_STRATEGY
import platform.zlib.Z_DEFLATED
import platform.zlib.Z_FINISH
import platform.zlib.Z_OK
import platform.zlib.Z_STREAM_END
import platform.zlib.deflate
import platform.zlib.deflateBound
import platform.zlib.deflateEnd
import platform.zlib.deflateInit2
import platform.zlib.z_stream

private const val LARGEST_WINDOW_BITS = 15
private const val GZIP_WRAPPER = 16
private const val DEFAULT_MEMORY_LEVEL = 8

@OptIn(ExperimentalForeignApi::class)
internal fun gzipped(bytes: ByteArray): ByteArray = memScoped {
    val stream = alloc<z_stream> {
        zalloc = null
        zfree = null
        opaque = null
    }
    val started = deflateInit2(stream.ptr, Z_DEFAULT_COMPRESSION, Z_DEFLATED, LARGEST_WINDOW_BITS + GZIP_WRAPPER, DEFAULT_MEMORY_LEVEL, Z_DEFAULT_STRATEGY)
    check(started == Z_OK) { "zlib did not start: $started" }
    try {
        val packed = ByteArray(deflateBound(stream.ptr, bytes.size.toULong()).toInt())
        val finished = bytes.usePinned { from ->
            packed.usePinned { to ->
                stream.next_in = if (bytes.isEmpty()) null else from.addressOf(0).reinterpret()
                stream.avail_in = bytes.size.toUInt()
                stream.next_out = to.addressOf(0).reinterpret()
                stream.avail_out = packed.size.toUInt()
                deflate(stream.ptr, Z_FINISH)
            }
        }
        check(finished == Z_STREAM_END) { "zlib did not finish: $finished" }
        packed.copyOf(stream.total_out.toInt())
    } finally {
        deflateEnd(stream.ptr)
    }
}
