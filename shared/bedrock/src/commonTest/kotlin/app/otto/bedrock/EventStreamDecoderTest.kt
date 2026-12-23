package app.otto.bedrock

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class EventStreamDecoderTest {
    private val zlibFrame = (
        "000000a000000057e00a84a80b3a6576656e742d74797065070011636f6e74656e74426c6f636b44656c74610d3a636f6e74656e742d74797065" +
            "0700106170706c69636174696f6e2f6a736f6e0d3a6d6573736167652d747970650700056576656e747b22636f6e74656e74426c6f636b496e" +
            "646578223a302c2264656c7461223a7b2274657874223a2248692e227d2c2270223a2261626364227de7dbd047"
        ).chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    @Test
    fun theCrcMatchesTheStandardCheckValue() {
        assertEquals(0xCBF43926.toInt(), Crc32.of("123456789".encodeToByteArray()))
    }

    @Test
    fun aFrameMadeByZlibDecodesToItsHeadersAndPayload() {
        val decoder = EventStreamDecoder()

        val message = EventStreamDecoder.message(decoder.feed(zlibFrame).single())
        decoder.end()

        assertEquals("contentBlockDelta", message.eventType)
        assertEquals("event", message.messageType)
        assertEquals("""{"contentBlockIndex":0,"delta":{"text":"Hi."},"p":"abcd"}""", message.payload.decodeToString())
    }

    @Test
    fun framesSplitAcrossReadsComeOutWholeAndInOrder() {
        val stream = EventFrames.event("messageStart", """{"role":"assistant"}""") + zlibFrame + EventFrames.event("messageStop", """{"stopReason":"end_turn"}""")
        val decoder = EventStreamDecoder()

        val types = stream.toList().chunked(7).flatMap { decoder.feed(it.toByteArray()) }.map { EventStreamDecoder.message(it).eventType }
        decoder.end()

        assertEquals(listOf("messageStart", "contentBlockDelta", "messageStop"), types)
    }

    @Test
    fun headersOfOtherTypesAreSkipped() {
        val intHeader = byteArrayOf(5) + ":tick".encodeToByteArray() + byteArrayOf(4) + EventFrames.int(42)
        val frame = EventFrames.frame(intHeader + EventFrames.stringHeaders(":event-type" to "metadata"), "{}".encodeToByteArray())

        val message = EventStreamDecoder.message(EventStreamDecoder().feed(frame).single())

        assertEquals(mapOf(":event-type" to "metadata"), message.headers)
    }

    @Test
    fun aBadMessageCrcFailsLoudly() {
        val broken = zlibFrame.copyOf().also { it[it.size - 10] = (it[it.size - 10] + 1).toByte() }

        val failed = assertFailsWith<BedrockFailed> { EventStreamDecoder().feed(broken) }

        assertEquals("event stream message failed its CRC", failed.message)
    }

    @Test
    fun aBadPreludeCrcFailsBeforeTheFrameArrives() {
        val broken = zlibFrame.copyOf().also { it[5] = (it[5] + 1).toByte() }

        val failed = assertFailsWith<BedrockFailed> { EventStreamDecoder().feed(broken.copyOf(12)) }

        assertEquals("event stream prelude failed its CRC", failed.message)
    }

    @Test
    fun aStreamThatStopsInsideAFrameFailsAtTheEnd() {
        val decoder = EventStreamDecoder()

        assertTrue(decoder.feed(zlibFrame.copyOf(40)).isEmpty())
        val failed = assertFailsWith<BedrockFailed> { decoder.end() }

        assertEquals("event stream ended inside a frame, 40 bytes left", failed.message)
    }
}
