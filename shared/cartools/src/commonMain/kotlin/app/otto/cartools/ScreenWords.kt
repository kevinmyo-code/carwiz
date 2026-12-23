package app.otto.cartools

import app.otto.voice.TestResults
import app.otto.voice.TestRun

val TestResults.Unavailable.sentence: String get() = reason.asSentence()

val TestRun.CannotRun.sentence: String get() = reason.asSentence()

internal fun String.capitalized(): String = replaceFirstChar(Char::uppercaseChar)

private fun String.asSentence(): String = capitalized().removeSuffix(".") + "."
