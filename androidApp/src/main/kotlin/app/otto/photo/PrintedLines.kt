package app.otto.photo

import android.graphics.Rect

private const val MOST_CODE_CHARS = 8
private const val COLUMN_GAP = "  "

class PrintedPiece(val text: String, val place: Rect)

fun printedLines(pieces: List<PrintedPiece>): List<String> {
    val names = mutableMapOf<PrintedPiece, PrintedPiece>()
    pieces.filter { it.text.looksLikeACode() }.forEach { code ->
        pieces.filter { it !in names.values && !it.text.looksLikeACode() && it.isRightOf(code) }.minByOrNull { it.place.left }?.let { names[code] = it }
    }
    return pieces.filterNot { it in names.values }.map { piece -> listOfNotNull(piece.text, names[piece]?.text).joinToString(COLUMN_GAP) }
}

private fun String.looksLikeACode(): Boolean = length <= MOST_CODE_CHARS && all(Char::isLetterOrDigit) && any(Char::isDigit)

private fun PrintedPiece.isRightOf(code: PrintedPiece): Boolean = place.left >= code.place.right && place.centerY() in code.place.top..code.place.bottom
