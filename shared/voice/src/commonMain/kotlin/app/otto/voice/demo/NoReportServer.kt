package app.otto.voice.demo

import app.otto.voice.ReportPost
import app.otto.voice.ReportServer

val NoReportServer = ReportServer { _, _ -> ReportPost.Refused("no_backend") }
