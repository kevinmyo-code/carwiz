package app.otto.sims

import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.file.FileSystemException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

object WholeFile {
    private const val MOST_MOVES = 40
    private val MOVE_AGAIN_AFTER = 50.milliseconds
    private const val BYTE_ORDER_MARK = "\uFEFF"

    suspend fun write(file: File, text: String) {
        val part = File(file.path + ".part")
        part.writeText(text)
        repeat(MOST_MOVES - 1) {
            if (moved(part, file)) return
            delay(MOVE_AGAIN_AFTER)
        }
        move(part, file)
    }

    fun read(file: File): String = try {
        Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(Files.readAllBytes(file.toPath()))).toString()
    } catch (unreadable: CharacterCodingException) {
        throw IllegalArgumentException("${file.name} is not UTF-8", unreadable)
    }.removePrefix(BYTE_ORDER_MARK).replace("\r\n", "\n")

    private fun moved(part: File, file: File): Boolean = try {
        move(part, file)
        true
    } catch (heldByAReader: FileSystemException) {
        false
    }

    private fun move(part: File, file: File) {
        Files.move(part.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE)
    }
}
