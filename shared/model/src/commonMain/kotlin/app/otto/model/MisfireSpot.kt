package app.otto.model

sealed interface MisfireSpot {
    val now: List<Int>
    val cylinders: List<Int> get() = now

    data class One(val cylinder: Int, val cameBack: Boolean = false) : MisfireSpot {
        override val now: List<Int> get() = listOf(cylinder)
    }

    data class Moved(val from: Int, val to: Int) : MisfireSpot {
        override val now: List<Int> get() = listOf(to)
        override val cylinders: List<Int> get() = listOf(from, to)
    }

    data class Several(override val now: List<Int>) : MisfireSpot
}
