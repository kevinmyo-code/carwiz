package app.otto.voice

class AskingTools(
    val clearCodes: ClearCodesTool,
    val deleteService: DeleteServiceTool,
    val setInterval: SetIntervalTool,
    val manageCar: ManageCarTool,
    val control: AppControlTool,
    val forget: ForgetTool,
) {
    fun interrupted() {
        clearCodes.interrupted()
        deleteService.interrupted()
        setInterval.interrupted()
        manageCar.interrupted()
        control.interrupted()
        forget.interrupted()
    }
}
