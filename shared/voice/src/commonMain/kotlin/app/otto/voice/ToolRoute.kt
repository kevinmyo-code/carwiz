package app.otto.voice

sealed interface ToolRoute {
    sealed interface OnCar : ToolRoute

    data class Task(val task: CarTask) : OnCar

    data class Switch(val to: CarSwitch) : OnCar

    data object Consult : ToolRoute

    data object Feedback : ToolRoute

    data object WatchDrive : ToolRoute

    data object ClearCodes : ToolRoute

    data object DeleteService : ToolRoute

    data object SetServiceInterval : ToolRoute

    data object ManageCar : ToolRoute

    data object ControlApp : ToolRoute

    data object Forget : ToolRoute
}

enum class CarTask { SummarizeLiveData, SaveCarDetails, LogService, EditService, ReadFreezeFrame, ReadMonitorTests, ConnectAdapter, FindObdPort, LookUpKnownIssues, CodePlaybook, LinkFix, RepairGuide, ReadDriveHistory, CheckFluidLeak, TroubleshootApp }

enum class CarSwitch { AnotherCar, GarageCar }
