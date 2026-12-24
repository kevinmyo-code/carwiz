package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.otto.voice.CallCard

sealed interface ChatItem {
    data class Said(val line: Int) : ChatItem

    data class Pages(val card: CallCard.WebPages) : ChatItem
}

private class PagesInPlace {
    private val linesAbove = mutableMapOf<CallCard.WebPages, Int>()

    fun items(lines: Int, pages: List<CallCard.WebPages>): List<ChatItem> {
        val at = pages.groupBy { linesAbove.getOrPut(it) { lines }.coerceAtMost(lines) }
        return (0..lines).flatMap { above -> at[above].orEmpty().map(ChatItem::Pages) + if (above < lines) listOf(ChatItem.Said(above)) else emptyList() }
    }
}

@Composable
fun rememberPagesInPlace(lines: Int, pages: List<CallCard.WebPages>): List<ChatItem> {
    val placed = remember { PagesInPlace() }
    return remember(placed, lines, pages) { placed.items(lines, pages) }
}
