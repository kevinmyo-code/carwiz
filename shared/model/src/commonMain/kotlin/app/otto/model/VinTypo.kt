package app.otto.model

fun Vin.isOneTypoFrom(other: Vin): Boolean {
    val apart = value.indices.filter { value[it] != other.value[it] }
    return when (apart.size) {
        1 -> true
        2 -> {
            val (first, second) = apart
            second == first + 1 && value[first] == other.value[second] && value[second] == other.value[first]
        }
        else -> false
    }
}
