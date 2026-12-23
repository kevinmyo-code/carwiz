package app.otto.ios

internal fun String.capitalized(): String = replaceFirstChar { it.titlecase() }
