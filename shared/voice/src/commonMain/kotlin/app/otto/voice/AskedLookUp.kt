package app.otto.voice

import app.otto.model.LeakingFluid

internal enum class AskedLookUp(
    val tool: OttoTool,
    private val arguments: Map<String, String> = emptyMap(),
    private val fits: (CarSnapshot, AdapterSeen) -> Boolean,
    private val isAsked: LookUpQuestion.() -> Boolean,
) {
    Recalls(
        OttoTool.LookUpKnownIssues,
        fits = { car, _ -> car.modelIsKnown },
        isAsked = { wantsToKnow && (says(LookUpWords.RECALLS) || says(LookUpWords.COMMON_FAULTS)) },
    ),
    Guides(
        OttoTool.RepairGuide,
        fits = { car, _ -> car !is CarSnapshot.Guest && car.modelIsKnown },
        isAsked = { wantsToKnow && says(LookUpWords.GUIDES) && !says(LookUpWords.NOT_A_JOB) },
    ),
    FreezeFrame(
        OttoTool.ReadFreezeFrame,
        fits = { _, adapter -> adapter.readsThisCar },
        isAsked = { wantsToKnow && says(LookUpWords.FREEZE_FRAME) || says(LookUpWords.TROUBLE) && says(LookUpWords.WHEN_IT_CAME_ON) && says(LookUpWords.STATE_ASKED) },
    ),
    MonitorTests(
        OttoTool.ReadMonitorTests,
        fits = { _, adapter -> adapter.readsThisCar },
        isAsked = { wantsToKnow && says(LookUpWords.MONITOR_TESTS) },
    ),
    FuelLeak(
        OttoTool.CheckFluidLeak,
        leaking(LeakingFluid.Fuel),
        fits = { _, _ -> true },
        isAsked = { tellsOfALeak && says(LookUpWords.FUEL_LEAK) },
    ),
    BrakeLeak(
        OttoTool.CheckFluidLeak,
        leaking(LeakingFluid.BrakeFluid),
        fits = { _, _ -> true },
        isAsked = { tellsOfALeak && says(LookUpWords.BRAKE_LEAK) && !says(LookUpWords.NOT_A_BRAKE_LEAK) },
    ),
    Port(
        OttoTool.FindObdPort,
        fits = { car, adapter -> car !is CarSnapshot.Guest && adapter !is AdapterSeen.ConnectedNow },
        isAsked = { (wantsToKnow || isLost) && says(LookUpWords.PORT) && (says(LookUpWords.FIND) || isLost) && !says(LookUpWords.OTHER_PORT) },
    ),
    Drives(
        OttoTool.ReadDriveHistory,
        fits = { car, _ -> car.ownSetup != null },
        isAsked = {
            wantsToKnow && !says(LookUpWords.NOW) &&
                (says(LookUpWords.HISTORY) || says(LookUpWords.PAST) && says(LookUpWords.LOOKS_BACK) && says(LookUpWords.READING))
        },
    ),
    ;

    companion object {
        private val CUES_THAT_ALLOW_LOOK_UPS = setOf(null, UserCue.Swearing, UserCue.CodesAsked)

        fun due(cue: UserCue?, said: String, before: List<ModelMessage>, car: CarSnapshot, adapter: AdapterSeen): List<ModelEvent.ToolCall> {
            if (cue !in CUES_THAT_ALLOW_LOOK_UPS) return emptyList()
            val question = LookUpQuestion(said, onAGuestCar = car is CarSnapshot.Guest)
            if (question.isSetAside) return emptyList()
            val called = before.filterIsInstance<ModelMessage.ToolCalled>().map { it.call.name }.toSet()
            return entries
                .filter { it.tool.toolName !in called && it.fits(car, adapter) && it.isAsked(question) }
                .map { ModelEvent.ToolCall(it.tool.toolName, it.arguments) }
        }
    }
}

private val CarSnapshot.modelIsKnown: Boolean get() = VehicleKey.of(details) != null

private fun leaking(fluid: LeakingFluid) = mapOf(OttoTool.FLUID_ARGUMENT to fluid.words.argument)
