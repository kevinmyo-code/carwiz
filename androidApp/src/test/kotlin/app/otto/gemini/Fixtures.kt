package app.otto.gemini

object Fixtures {
    fun text(name: String): String {
        val stream = checkNotNull(Fixtures::class.java.getResourceAsStream("/$name")) { "no fixture $name" }
        return stream.bufferedReader().use { it.readText() }
    }
}
