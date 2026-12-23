package app.otto.voice

import app.otto.model.EntrySource
import app.otto.model.RepairGroup
import app.otto.model.RepairKind
import app.otto.model.TroubleCodeFormat

internal object LinkFixTool {
    const val CODE = "code"
    const val KIND = "kind"

    val parameters = listOf(
        ToolParameter(CODE, ParameterType.Text, "The trouble code the repair was for, such as P0171."),
        ToolParameter(KIND, ParameterType.OneOf(RepairKind.entries.filter { it.group == RepairGroup.TroubleCode }.map { it.wire }), "What the repair fixed or replaced, or ${RepairKind.Other.wire}."),
    )

    val logged: Map<String, (String) -> String?> = mapOf(
        CODE to { code -> code.takeIf(TroubleCodeFormat::matches) },
        KIND to { kind -> kind.takeIf { RepairKind.ofWire(it) != null } },
    )

    fun asked(open: List<CallDiagnosis>): String? {
        if (open.isEmpty()) return null
        val diagnoses = open.joinToString(" and ") { diagnosis ->
            "${diagnosis.codes.joinToString(" and ")} (likely repairs in order: ${diagnosis.kinds.joinToString { it.wire }})"
        }
        return "The car has an open diagnosis for $diagnoses. Tell the user it is saved, then ask in one short question whether this " +
            "repair was for it, such as \"Was that for the ${open.first().codes.first()}?\" If they say yes, call ${OttoTool.LinkFix.toolName} " +
            "with the code and the kind of repair."
    }

    suspend fun link(arguments: Map<String, String>, car: CarSnapshot, book: MaintenanceBook): ToolAnswer {
        val setup = car.ownSetup ?: return ToolAnswer.Told(NO_CAR)
        val said = arguments[CODE]?.trim()?.uppercase()
        val code = said?.takeIf { setup.openCodedDiagnoses.any { open -> it in open.codes } }
            ?: return ToolAnswer.Told("Nothing was linked: ${notOpen(said, setup.openCodedDiagnoses)}")
        val kind = arguments[KIND]?.trim()?.let(RepairKind::ofWire)
            ?: return ToolAnswer.Told("Nothing was linked: $KIND must be one of the listed repair kinds. Send ${RepairKind.Other.wire} if none fits.")
        val target = NumberedEntry.all(setup.log).lastOrNull { it.entry.source == EntrySource.Call && it.entry.work.canCureAnEngineProblem }
            ?: return ToolAnswer.Told("Nothing was linked: no repair was saved on a call. Save it with ${OttoTool.LogService.toolName} first.")
        return ToolAnswer.Told(
            when (book.linkFix(target, code, kind)) {
                FixLink.Saved -> "Linked the repair to $code, with the ${kind.said} as what fixed it. The app watches the next scans to confirm the fix. " +
                    "Tell the user in one short sentence."
                FixLink.NoCar -> NO_CAR
                FixLink.Moved -> "Nothing was linked: the maintenance log changed since you read it. Call ${OttoTool.LinkFix.toolName} again."
                FixLink.NotOpen -> "Nothing was linked: ${notOpen(code, emptyList())}"
            },
        )
    }

    private fun notOpen(code: String?, open: List<CallDiagnosis>): String = when {
        open.isEmpty() -> "the car has no open diagnosis."
        else -> "the car has no open diagnosis for ${code ?: "that code"}. Its open diagnoses are for ${open.joinToString { it.codes.joinToString(" and ") }}."
    }

    private const val NO_CAR = "Nothing was linked: the user has no car in the garage."
}
