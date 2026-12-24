package app.otto.voice

internal class ModelWords {
    private val tag = ToneTag()
    private val plain = PlainWords()
    val toneHead: ToneRead? get() = tag.head

    fun feed(delta: String): String = plain.feed(tag.feed(delta))

    fun end(): String = plain.feed(tag.end()) + plain.end()
}
