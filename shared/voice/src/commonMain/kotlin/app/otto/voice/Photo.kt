package app.otto.voice

class Photo(val bytes: ByteArray, val type: PhotoType) {
    init {
        require(bytes.isNotEmpty()) { "a photo has no bytes" }
        if (bytes.size > MAX_BYTES) throw PhotoTooBig(bytes.size)
    }

    override fun toString() = "${type.mime} photo of ${bytes.size} bytes"

    companion object {
        const val MAX_BYTES = 4 * 1024 * 1024
        const val LONG_EDGE_PX = 1600
        const val JPEG_QUALITY = 85
    }
}
