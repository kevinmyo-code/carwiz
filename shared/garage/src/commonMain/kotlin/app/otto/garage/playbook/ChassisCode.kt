package app.otto.garage.playbook

internal data class ChassisCode(
    val make: String,
    val codes: Set<String>,
    val models: Set<String>,
    val years: IntRange,
    val means: String? = null,
) {
    fun plainName(make: String, model: String, year: Int): String? {
        if (!make.sameNameAs(this.make) || year !in years) return null
        val words = model.split(NOT_A_NAME).filter { it.isNotEmpty() }
        val rest = words.filterNot { word -> codes.any { it.equals(word, ignoreCase = true) } }
        if (rest.size == words.size) return null
        val name = models.firstOrNull { it.sameNameAs(rest.joinToString(" ")) }
        return if (name != null || rest.isEmpty()) means ?: name else null
    }

    private companion object {
        val NOT_A_NAME = Regex("[^\\p{L}\\p{N}]+")
    }
}

internal fun withoutChassisCode(make: String, model: String, year: Int): String? = chassisCodes.firstNotNullOfOrNull { it.plainName(make, model, year) }

internal fun String.sameNameAs(other: String): Boolean = squeezed() == other.squeezed()

internal fun String.squeezed(): String = filter { it.isLetterOrDigit() }.uppercase()
