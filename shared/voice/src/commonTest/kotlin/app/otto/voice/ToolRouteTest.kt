package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class ToolRouteTest {
    private val routes = mapOf(
        "summarize_live_data" to ToolRoute.Task(CarTask.SummarizeLiveData),
        "save_car_details" to ToolRoute.Task(CarTask.SaveCarDetails),
        "log_service" to ToolRoute.Task(CarTask.LogService),
        "edit_service" to ToolRoute.Task(CarTask.EditService),
        "delete_service" to ToolRoute.DeleteService,
        "read_freeze_frame" to ToolRoute.Task(CarTask.ReadFreezeFrame),
        "read_monitor_tests" to ToolRoute.Task(CarTask.ReadMonitorTests),
        "connect_adapter" to ToolRoute.Task(CarTask.ConnectAdapter),
        "find_obd_port" to ToolRoute.Task(CarTask.FindObdPort),
        "look_up_known_issues" to ToolRoute.Task(CarTask.LookUpKnownIssues),
        "code_playbook" to ToolRoute.Task(CarTask.CodePlaybook),
        "consult" to ToolRoute.Consult,
        "send_feedback" to ToolRoute.Feedback,
        "watch_drive" to ToolRoute.WatchDrive,
        "use_another_car" to ToolRoute.Switch(CarSwitch.AnotherCar),
        "use_garage_car" to ToolRoute.Switch(CarSwitch.GarageCar),
        "clear_codes" to ToolRoute.ClearCodes,
        "set_service_interval" to ToolRoute.SetServiceInterval,
        "link_fix" to ToolRoute.Task(CarTask.LinkFix),
        "repair_guide" to ToolRoute.Task(CarTask.RepairGuide),
        "read_drive_history" to ToolRoute.Task(CarTask.ReadDriveHistory),
        "check_fluid_leak" to ToolRoute.Task(CarTask.CheckFluidLeak),
        "manage_car" to ToolRoute.ManageCar,
        "control_app" to ToolRoute.ControlApp,
        "forget" to ToolRoute.Forget,
        "troubleshoot_app" to ToolRoute.Task(CarTask.TroubleshootApp),
    )

    private fun call(name: String) = ModelEvent.ToolCall(name, emptyMap())

    @Test
    fun everyToolNamesItsRoute() {
        assertEquals(routes, OttoTool.entries.associate { it.toolName to it.route })
    }

    @Test
    fun onCarPlacesEachTaskAndEachSwitch() {
        val onCar = routes.filterValues { it is ToolRoute.OnCar }
        assertEquals(onCar, onCar.keys.associateWith { OttoTool.onCar(call(it)) })
    }

    @Test
    fun onCarRefusesTheToolsThatRunThroughTheirOwnPartOfTheCall() {
        listOf("consult", "send_feedback", "watch_drive", "clear_codes", "delete_service", "set_service_interval", "manage_car", "control_app", "forget").forEach { name ->
            assertFailsWith<IllegalStateException> { OttoTool.onCar(call(name)) }
        }
    }

    @Test
    fun taskPlacesEachCarTask() {
        val tasks = routes.mapNotNull { (name, route) -> (route as? ToolRoute.Task)?.let { name to it.task } }.toMap()
        assertEquals(CarTask.entries.toSet(), tasks.values.toSet())
        assertEquals(tasks, tasks.keys.associateWith { OttoTool.task(call(it)) })
    }

    @Test
    fun taskRefusesTheCarSwitchesAndTheToolsOffTheCar() {
        routes.filterValues { it !is ToolRoute.Task }.keys.forEach { name ->
            assertFailsWith<IllegalStateException> { OttoTool.task(call(name)) }
        }
    }

    @Test
    fun aToolOttoDoesNotHaveFailsLoudlyEverywhereItIsRouted() {
        val unknown = "switch_car"
        assertFailsWith<IllegalStateException> { OttoTool.named(unknown) }
        assertFailsWith<IllegalStateException> { OttoTool.onCar(call(unknown)) }
        assertFailsWith<IllegalStateException> { OttoTool.task(call(unknown)) }
        assertFalse(call(unknown).switchesCar)
    }

    @Test
    fun onlyTheToolsThatMayMoveTheCallToAnotherCarSwitchTheCar() {
        assertEquals(setOf("use_another_car", "use_garage_car", "manage_car"), routes.keys.filter { call(it).switchesCar }.toSet())
    }
}
