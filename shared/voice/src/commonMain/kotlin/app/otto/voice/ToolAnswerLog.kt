package app.otto.voice

import kotlin.time.Duration
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

data class AnsweredTool(val at: Duration, val tool: String, val answer: String)

class ToolAnswerLog {
    private val lock = SynchronizedObject()
    private var kept: List<AnsweredTool> = emptyList()

    fun add(at: Duration, tool: String, answer: String) {
        synchronized(lock) { if (kept.size < ANSWERS) kept = kept + AnsweredTool(at, tool, if (tool == OttoTool.Forget.toolName) FORGET_WITHHELD else answer.take(ANSWER_CHARS)) }
    }

    fun answers(): List<AnsweredTool> = synchronized(lock) { kept }

    companion object {
        const val ANSWERS = 200
        const val FORGET_WITHHELD = "(not kept: it names what the user asked to forget)"
        const val ANSWER_CHARS = 4_000
    }
}
