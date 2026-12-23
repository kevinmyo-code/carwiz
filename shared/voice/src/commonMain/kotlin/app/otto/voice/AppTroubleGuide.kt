package app.otto.voice

internal object AppTroubleGuide {
    private val TROUBLE =
        "When the user has trouble with this app, or with an adapter that keeps dropping or gives no data, call ${OttoTool.TroubleshootApp.toolName} and help from its answer."

    private val NOT_CONNECTED = "To connect an adapter, call ${OttoTool.ConnectAdapter.toolName} first."

    fun text(state: BriefState): String = if (state.adapter is AdapterSeen.ConnectedNow) TROUBLE else "$TROUBLE $NOT_CONNECTED"
}
