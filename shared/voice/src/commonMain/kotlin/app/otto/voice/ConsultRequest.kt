package app.otto.voice

data class ConsultRequest(
    val why: ConsultWhy,
    val question: String,
    val car: String,
    val codes: List<String>,
    val facts: String,
    val talk: List<TalkLine> = emptyList(),
)
