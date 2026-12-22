package app.otto.backend

import app.otto.garage.ReportSealer
import app.otto.garage.SealAnswer

object NoReportSealer : ReportSealer {
    override val checkPage: String = ""

    override suspend fun seal(sha256: String): SealAnswer = SealAnswer.NotSealed("this build has no OTTO_BACKEND_URL, so it has no Otto backend")
}
