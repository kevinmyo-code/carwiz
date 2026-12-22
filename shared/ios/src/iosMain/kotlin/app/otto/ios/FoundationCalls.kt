package app.otto.ios

import app.otto.backend.AnswerUse
import app.otto.backend.Http
import app.otto.backend.HttpMethod
import platform.Foundation.NSURLComponents
import platform.Foundation.NSURLQueryItem
import app.otto.backend.HttpAnswer as BackendAnswer
import app.otto.backend.HttpRequest as BackendRequest

internal class FoundationCalls(private val http: FoundationHttp) : Http {
    override suspend fun send(request: BackendRequest): BackendAnswer {
        val answer = http.send(HttpRequest(urlOf(request), methodOf(request.method), headersOf(request), bodyOf(request), request.readTimeout))
        return when (request.answer) {
            AnswerUse.ReadBody -> BackendAnswer(answer.status, answer.body)
            AnswerUse.StatusOnly -> BackendAnswer(answer.status, "")
        }
    }

    private fun urlOf(request: BackendRequest): String {
        if (request.query.isEmpty()) return request.url
        val url = NSURLComponents.componentsWithString(request.url) ?: throw TransportFailed("not a URL: ${request.url}")
        url.queryItems = request.query.map { (name, value) -> NSURLQueryItem.queryItemWithName(name, value) }
        // CONSTRAINT: NSURLComponents leaves a plus sign unescaped in a query, and the backend reads it as a space.
        url.percentEncodedQuery = url.percentEncodedQuery?.replace("+", "%2B")
        return url.string ?: throw TransportFailed("not a URL: ${request.url}")
    }

    private fun methodOf(method: HttpMethod): String = when (method) {
        HttpMethod.Get -> "GET"
        HttpMethod.Post -> "POST"
        HttpMethod.Put -> "PUT"
        HttpMethod.Patch -> "PATCH"
        HttpMethod.Delete -> "DELETE"
    }

    private fun headersOf(request: BackendRequest): Map<String, String> =
        request.json?.let { request.headers + (CONTENT_TYPE to JSON) } ?: request.headers

    private fun bodyOf(request: BackendRequest): String? = when (request.method) {
        HttpMethod.Post, HttpMethod.Put, HttpMethod.Patch -> request.json.orEmpty()
        HttpMethod.Get, HttpMethod.Delete -> request.json
    }

    private companion object {
        const val CONTENT_TYPE = "Content-Type"
        const val JSON = "application/json"
    }
}
