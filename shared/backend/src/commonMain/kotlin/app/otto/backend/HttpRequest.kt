package app.otto.backend

import kotlin.time.Duration

data class HttpRequest(
    val method: HttpMethod,
    val url: String,
    val query: List<Pair<String, String>> = emptyList(),
    val headers: Map<String, String> = emptyMap(),
    val json: String? = null,
    val readTimeout: Duration? = null,
    val answer: AnswerUse = AnswerUse.ReadBody,
)

enum class HttpMethod { Get, Post, Put, Patch, Delete }

enum class AnswerUse { ReadBody, StatusOnly }
