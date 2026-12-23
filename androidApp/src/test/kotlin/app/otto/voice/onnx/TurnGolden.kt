package app.otto.voice.onnx

import ai.onnxruntime.OrtSession
import app.otto.voice.AudioWindow
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.time.TimeSource
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object TurnGolden {
    private val meta: JsonObject by lazy { Json.parseToJsonElement(String(bytes("golden.json"))).jsonObject }

    fun pcm(name: String): ShortArray {
        val samples = ByteBuffer.wrap(bytes("golden_$name.pcm")).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        return ShortArray(samples.remaining()).also { samples.get(it) }
    }

    fun windows(name: String): List<AudioWindow> = pcm(name).toList().chunked(AudioWindow.SAMPLES) { AudioWindow(it.toShortArray(), TimeSource.Monotonic.markNow()) }

    fun features(name: String): FloatArray {
        val values = ByteBuffer.wrap(bytes("golden_$name.f32")).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
        return FloatArray(values.remaining()).also { values.get(it) }
    }

    fun sileroShort(): List<Float> = meta.getValue("silero_short").jsonArray.map { it.jsonPrimitive.content.toFloat() }

    fun turnOne(name: String): List<Float> = meta.getValue("turn_one").jsonObject.getValue(name).jsonArray.map { it.jsonPrimitive.content.toFloat() }

    fun asset(path: String): ByteArray = File("src/main/assets/$path").readBytes()

    fun session(path: String, threads: Int): OrtSession = onnxSession(asset(path), threads)

    private fun bytes(name: String): ByteArray =
        requireNotNull(TurnGolden::class.java.getResourceAsStream("/turn/$name")) { "missing /turn/$name" }.use { it.readBytes() }
}
