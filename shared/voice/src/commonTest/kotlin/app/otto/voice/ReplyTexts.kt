package app.otto.voice

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList

fun replyOf(vararg pieces: String, tone: Tone = Tone.Advisor): Flow<ReplyText> = pieces.map { ReplyText(it, tone) }.asFlow()

suspend fun Flow<ReplyText>.words(): List<String> = map { it.words }.toList()
