package app.otto.voice

object ToolOffer {
    fun of(state: BriefState, conversation: List<ModelMessage>): List<OttoTool> {
        val called = conversation.filterIsInstance<ModelMessage.ToolCalled>().map { it.call.name }.toSet()
        return OttoTool.entries.filter { offered(it, state) || it.toolName in called }
    }

    private fun offered(tool: OttoTool, state: BriefState): Boolean = when (tool) {
        OttoTool.FindObdPort -> state.adapter !is AdapterSeen.ConnectedNow
        OttoTool.UseGarageCar -> state.car is CarSnapshot.Guest
        OttoTool.EditService, OttoTool.DeleteService -> MaintenanceFacts.changeable(state.car)
        OttoTool.SetServiceInterval -> MaintenanceFacts.intervalsSettable(state.car)
        OttoTool.LinkFix -> MaintenanceFacts.fixLinkable(state.car)
        OttoTool.SummarizeLiveData,
        OttoTool.SaveCarDetails,
        OttoTool.LogService,
        OttoTool.ReadFreezeFrame,
        OttoTool.ReadMonitorTests,
        OttoTool.ConnectAdapter,
        OttoTool.LookUpKnownIssues,
        OttoTool.Consult,
        OttoTool.SendFeedback,
        OttoTool.WatchDrive,
        OttoTool.UseAnotherCar,
        OttoTool.ClearCodes,
        OttoTool.CodePlaybook,
        OttoTool.RepairGuide,
        OttoTool.ReadDriveHistory,
        OttoTool.CheckFluidLeak,
        OttoTool.ManageCar,
        OttoTool.ControlApp,
        OttoTool.Forget,
        OttoTool.TroubleshootApp,
        -> true
    }
}
