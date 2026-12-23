package app.otto.voice

internal class RoundWords(val from: Int) {
    val said = StringBuilder()
    private var kept = false

    fun keepOnce(keep: (String) -> Unit) {
        if (kept || said.isEmpty()) return
        kept = true
        keep(said.toString())
    }
}
