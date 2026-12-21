package app.otto.backend

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

internal sealed interface StoredTokenDelete {
    data object Gone : StoredTokenDelete

    data class Failed(val why: String) : StoredTokenDelete
}

internal suspend fun deleteWithStoredToken(http: Http, token: InstallToken, url: String): StoredTokenDelete {
    val stored = try {
        withContext(Dispatchers.IO) { token.stored() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        return StoredTokenDelete.Failed("install token not read: ${e::class.simpleName}")
    } ?: return StoredTokenDelete.Gone
    val request = HttpRequest(HttpMethod.Delete, url, headers = mapOf(BearerHeader.header(stored)), answer = AnswerUse.StatusOnly)
    val answer = try {
        http.send(request)
    } catch (e: TransportException) {
        return StoredTokenDelete.Failed("network: ${e::class.simpleName}")
    }
    return if (answer.status in GONE) StoredTokenDelete.Gone else StoredTokenDelete.Failed("http_${answer.status}")
}

private val GONE = setOf(204, BearerHeader.REFUSED)
