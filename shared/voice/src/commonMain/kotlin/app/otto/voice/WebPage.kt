package app.otto.voice

data class WebPage(val title: String, val url: String) {
    val site: String = checkNotNull(siteOf(url)) { "a web page has an https address, not $url" }

    companion object {
        private val HTTPS = Regex("""https://((?:[a-z0-9](?:[a-z0-9-]*[a-z0-9])?\.)+[a-z][a-z0-9-]*[a-z0-9])(?::\d+)?(?:[/?#]\S*)?""", RegexOption.IGNORE_CASE)

        fun of(title: String?, url: String?): WebPage? {
            val site = siteOf(url?.trim() ?: return null) ?: return null
            return WebPage(title?.trim()?.ifEmpty { null } ?: site, url.trim())
        }

        private fun siteOf(url: String): String? = HTTPS.matchEntire(url)?.groupValues?.get(1)?.lowercase()?.removePrefix("www.")
    }
}
