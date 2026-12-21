package app.otto.voice

internal object TurnTags {
    private val tag = Regex("""\bt(\d+)\b""")

    fun said(turn: Int, chars: Int): String = "t$turn ".padEnd(chars, 'a').trimEnd()

    fun turnsIn(text: String): List<Int> = tag.findAll(text).map { it.groupValues[1].toInt() }.toList()
}
