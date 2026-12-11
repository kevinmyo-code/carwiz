package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PhotoTest {
    @Test
    fun aPhotoUpToTheCapIsKept() {
        assertEquals(Photo.MAX_BYTES, Photo(ByteArray(Photo.MAX_BYTES), PhotoType.Jpeg).bytes.size)
    }

    @Test
    fun aPhotoOverTheCapFailsLoudly() {
        val tooBig = assertFailsWith<PhotoTooBig> { Photo(ByteArray(Photo.MAX_BYTES + 1), PhotoType.Jpeg) }
        assertEquals(Photo.MAX_BYTES + 1, tooBig.size)
    }

    @Test
    fun anEmptyPhotoFailsLoudly() {
        assertFailsWith<IllegalArgumentException> { Photo(ByteArray(0), PhotoType.Jpeg) }
    }

    @Test
    fun aPhotoDescribesItselfWithoutItsBytesSoItCanBeLogged() {
        assertEquals("image/jpeg photo of 4 bytes", aCoolantLeak.toString())
    }
}
