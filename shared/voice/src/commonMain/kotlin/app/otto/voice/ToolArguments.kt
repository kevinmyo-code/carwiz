package app.otto.voice

internal object ToolArguments {
    private val shownAsSent = setOf("item", "not_known", "confirmed", "odometer_confirmed", "electric_motor", "fuel", "seconds")
    private const val LONGEST_SHOWN = 40
    private val unsafe = Regex("[^A-Za-z0-9_,.-]")

    fun logged(arguments: Map<String, String>): String = arguments.entries.sortedBy { it.key }.joinToString(",") { (name, value) ->
        "$name:" + if (name in shownAsSent) value.replace(unsafe, "").take(LONGEST_SHOWN) else "given"
    }
}
