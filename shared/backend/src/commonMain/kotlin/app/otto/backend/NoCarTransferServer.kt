package app.otto.backend

import app.otto.garage.CarTransferServer
import app.otto.garage.TransferAnswer
import app.otto.garage.TransferLink
import app.otto.garage.TransferRefusal

object NoCarTransferServer : CarTransferServer {
    private val none = TransferAnswer.Refused(TransferRefusal.NoAnswer)

    override fun address(link: TransferLink): String = ""

    override suspend fun offer(claim: String, sealed: ByteArray) = none

    override suspend fun state(code: String) = none

    override suspend fun cancel(code: String) = none

    override suspend fun open(code: String, claim: String) = none

    override suspend fun take(code: String, claim: String) = none

    override suspend fun received(code: String, claim: String) = none
}
