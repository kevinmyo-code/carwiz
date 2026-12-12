package app.otto.voice

class PhotoTooBig(val size: Int) : IllegalArgumentException("a photo of $size bytes is over the cap of ${Photo.MAX_BYTES} bytes")
