package app.otto.sims

import java.io.File

class RubyConstants(private val file: File) {
    private val source = file.readText()

    fun text(name: String): String = QUOTED.findAll(value(name, """(?:"[^"]*"[\s\\]*)+""")).joinToString("") { it.groupValues[1] }

    fun whole(name: String): Int = value(name, """[\d_]+""").replace("_", "").toInt()

    private fun value(name: String, pattern: String): String =
        requireNotNull(Regex("""\b$name = ($pattern)""").find(source)) { "${file.name} no longer sets $name the way this test reads it" }.groupValues[1]

    private companion object {
        val QUOTED = Regex(""""([^"]*)"""")
    }
}
