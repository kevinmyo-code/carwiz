package app.otto.voice

import app.otto.model.CarDetails

interface RepairGuideBook {
    fun forCar(car: CarDetails): List<GuideFacts>
}

data class GuideFacts(
    val id: String,
    val title: String,
    val signs: String,
    val difficulty: GuideDifficulty,
    val time: String,
    val tools: List<String>,
    val parts: List<String>,
    val steps: List<String>,
    val cautions: List<String>,
    val source: String,
)

enum class GuideDifficulty(val spoken: String) { Easy("easy"), Moderate("moderate"), Hard("hard") }
