package app.otto.voice

fun interface ReportServer {
    suspend fun post(id: String, report: Feedback): ReportPost
}

sealed interface ReportPost {
    data object Kept : ReportPost

    data class Refused(val cause: String) : ReportPost

    data class NotNow(val cause: String) : ReportPost
}
