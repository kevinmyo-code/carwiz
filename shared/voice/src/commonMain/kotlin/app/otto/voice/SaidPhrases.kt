package app.otto.voice

internal const val WORD_END = "( |$)"
internal const val WORDS = "( [a-z0-9']+)"

internal fun anyPhrase(vararg patterns: String): String = patterns.joinToString("|", "(", ")")

internal fun saysAnyPhrase(vararg patterns: String): Regex = Regex("(^| )${anyPhrase(*patterns)}(?![a-z0-9'])")
