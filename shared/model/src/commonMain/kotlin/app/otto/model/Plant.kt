package app.otto.model

data class Plant(val city: String? = null, val state: String? = null, val country: String? = null) {
    init {
        require(city != null || state != null || country != null) { "a plant needs a place" }
    }

    val place: String
        get() {
            val near = city ?: state ?: return withArticle(checkNotNull(country))
            val far = if (city != null && state != null && (country == null || country in KNOWN_BY_STATE)) state else country
            return listOfNotNull(near, far).joinToString(", ")
        }

    private companion object {
        val KNOWN_BY_STATE = setOf("United States", "Canada")
        val SAID_WITH_ARTICLE = setOf("United States", "United Kingdom", "Netherlands", "Czech Republic")

        fun withArticle(country: String): String = if (country in SAID_WITH_ARTICLE) "the $country" else country
    }
}
