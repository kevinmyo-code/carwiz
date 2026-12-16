package app.otto.backend

class BackendInstallRemoval(private val http: Http, backend: String) : InstallRemoval {
    private val install = "${backend.trimEnd('/')}/install"

    override suspend fun remove(token: String) {
        val answer = http.send(HttpRequest(HttpMethod.Delete, install, headers = mapOf(BearerHeader.header(token)), answer = AnswerUse.StatusOnly))
        if (answer.status !in GONE) throw BackendRefused("install deletion answered ${answer.status}")
    }

    private companion object {
        val GONE = setOf(204, BearerHeader.REFUSED)
    }
}
