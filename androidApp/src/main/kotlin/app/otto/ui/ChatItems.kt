package app.otto.ui

import app.otto.voice.CallCard

sealed interface ChatItem {
    data class Said(val line: Int) : ChatItem

    data class Pages(val card: CallCard.WebPages) : ChatItem
}

fun chatItems(lines: Int, pages: List<CallCard.WebPages>): List<ChatItem> {
    val at = pages.groupBy { it.linesAbove.coerceAtMost(lines) }
    return (0..lines).flatMap { above -> at[above].orEmpty().map(ChatItem::Pages) + if (above < lines) listOf(ChatItem.Said(above)) else emptyList() }
}
