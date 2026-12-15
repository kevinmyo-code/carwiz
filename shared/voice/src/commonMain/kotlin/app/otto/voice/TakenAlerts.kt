package app.otto.voice

internal class TakenAlerts(private val waiting: List<WaitingAlert>) : DueNotice {
    private var given = false

    override val turn = ModelMessage.AppNoticed.Drive(waiting.map { it.told() })

    fun giveBack(): List<WaitingAlert> {
        if (given) return emptyList()
        given = true
        return waiting
    }
}
