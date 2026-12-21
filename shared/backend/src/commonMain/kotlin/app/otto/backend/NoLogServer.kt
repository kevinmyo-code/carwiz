package app.otto.backend

import app.otto.garage.LogBatch
import app.otto.garage.LogDelete
import app.otto.garage.LogSent
import app.otto.garage.LogUploads

object NoLogServer : LogUploads {
    override suspend fun upload(batch: LogBatch): LogSent = LogSent.Refused("this build has no OTTO_BACKEND_URL, so it has no Otto backend")

    override suspend fun deleteAll(): LogDelete = LogDelete.Done
}
