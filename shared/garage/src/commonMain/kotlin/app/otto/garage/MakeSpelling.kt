package app.otto.garage

import app.otto.garage.playbook.squeezed

private const val ONE_TYPO_FROM_LENGTH = 4
private const val TWO_TYPOS_FROM_LENGTH = 8

internal fun String.isSpelledLike(other: String): Boolean =
    squeezed().isWithinTyposOf(other.squeezed()) || firstWord().isWithinTyposOf(other.firstWord())

private fun String.firstWord(): String = trim().takeWhile(Char::isLetterOrDigit).uppercase()

private fun String.isWithinTyposOf(other: String): Boolean = typosFrom(other) <= when (minOf(length, other.length)) {
    in 0..<ONE_TYPO_FROM_LENGTH -> return false
    in ONE_TYPO_FROM_LENGTH..<TWO_TYPOS_FROM_LENGTH -> 1
    else -> 2
}

private fun String.typosFrom(other: String): Int {
    val typos = Array(length + 1) { row -> IntArray(other.length + 1) { column -> if (row == 0) column else row } }
    for (row in 1..length) for (column in 1..other.length) {
        val changed = typos[row - 1][column - 1] + if (this[row - 1] == other[column - 1]) 0 else 1
        val swapped = if (endsSwapped(other, row, column)) typos[row - 2][column - 2] + 1 else changed
        typos[row][column] = minOf(typos[row - 1][column] + 1, typos[row][column - 1] + 1, minOf(changed, swapped))
    }
    return typos[length][other.length]
}

private fun String.endsSwapped(other: String, row: Int, column: Int): Boolean =
    row > 1 && column > 1 && this[row - 1] == other[column - 2] && this[row - 2] == other[column - 1]
