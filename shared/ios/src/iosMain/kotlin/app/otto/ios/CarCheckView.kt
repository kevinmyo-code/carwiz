package app.otto.ios

import app.otto.cartools.ReadTrouble
import app.otto.cartools.trouble
import app.otto.model.Units
import app.otto.voice.GuestReason
import app.otto.voice.check.CarCheck
import app.otto.voice.check.CheckHeadline
import app.otto.voice.check.CheckStep
import app.otto.voice.check.RecordSite
import app.otto.voice.check.VinEntry
import app.otto.voice.check.VinTrouble
import app.otto.voice.check.canEdit
import app.otto.voice.check.canFixMismatch
import app.otto.voice.check.headlineFix

class CarCheckView internal constructor(val reason: String, val callLive: Boolean, val entry: VinEntryView?, val step: CheckStepView, val found: CheckedCarView?)

class VinEntryView internal constructor(val text: String, val trouble: VinTroubleView?)

sealed class VinTroubleView

object NotAVinView : VinTroubleView()

class OwnCarVinView internal constructor(val key: String, val name: String) : VinTroubleView()

sealed class CheckStepView

object CheckWaitingView : CheckStepView()

object CheckLookingUpView : CheckStepView()

object CheckReadingView : CheckStepView()

class CheckReadFailedView internal constructor(val problem: String) : CheckStepView()

object CheckNoneNamedView : CheckStepView()

object CheckNotFinishedView : CheckStepView()

class CheckLastInOwnCarView internal constructor(val name: String) : CheckStepView()

class CheckReadOwnCarView internal constructor(val key: String, val name: String) : CheckStepView()

class CheckedCarView internal constructor(
    val name: String?,
    val shortName: String?,
    val headline: CheckHeadlineView,
    val alarm: Boolean,
    val fix: String?,
    val differingVins: DifferingVinsView?,
    val canKeepVin: Boolean,
    val vinSays: VinSaysView?,
    val carSays: CarSaysView?,
    val reports: CheckReportsView?,
    val asksReason: Boolean,
    val sites: List<CheckSiteView>,
)

class DifferingVinsView internal constructor(val typed: String, val fromCar: String, val canFix: Boolean)

class CheckSiteView internal constructor(val name: String, val url: String)

internal fun carCheckView(check: CarCheck, callLive: Boolean, units: Units): CarCheckView {
    val editing = check.canEdit(callLive)
    return CarCheckView(
        reason = check.reason.name,
        callLive = callLive,
        entry = check.entry?.takeIf { editing }?.let(::entryView),
        step = stepView(check.step),
        found = (check as? CarCheck.Known)?.let { checkedCarView(it, callLive, units) },
    )
}

private fun entryView(entry: VinEntry): VinEntryView = VinEntryView(
    entry.text,
    when (val trouble = entry.trouble) {
        null -> null
        is VinTrouble.NotAVin -> NotAVinView
        is VinTrouble.OwnCar -> OwnCarVinView(trouble.id.value, trouble.name)
    },
)

private fun stepView(step: CheckStep): CheckStepView = when (step) {
    CheckStep.Waiting -> CheckWaitingView
    is CheckStep.LookingUp -> CheckLookingUpView
    CheckStep.Reading -> CheckReadingView
    is CheckStep.LastInOwnCar -> CheckLastInOwnCarView(step.name)
    is CheckStep.ReadOwnCar -> CheckReadOwnCarView(step.id.value, step.name)
    is CheckStep.ReadStopped -> when (val trouble = step.why.trouble) {
        is ReadTrouble.Problem -> CheckReadFailedView(trouble.problem.name)
        ReadTrouble.NoneNamedLikeAnAdapter -> CheckNoneNamedView
        ReadTrouble.DidNotFinish -> CheckNotFinishedView
    }
}

private fun checkedCarView(check: CarCheck.Known, callLive: Boolean, units: Units): CheckedCarView {
    val guest = check.guest
    val headline = check.headline
    return CheckedCarView(
        name = check.name,
        shortName = check.shortName,
        headline = checkHeadlineView(headline, guest, units),
        alarm = headline.isAlarm,
        fix = check.headlineFix(callLive)?.name,
        differingVins = (headline as? CheckHeadline.VinsDiffer)?.let { DifferingVinsView(it.typed.value, it.fromCar.value, canFix = check.canFixMismatch(callLive)) },
        canKeepVin = guest.vin != null,
        vinSays = vinSaysView(check, callLive),
        carSays = carSaysView(guest, units),
        reports = checkReportsView(check.model),
        asksReason = check.canEdit(callLive) && check.reason == GuestReason.Other,
        sites = if (check.reason == GuestReason.Buying) RecordSite.entries.map { CheckSiteView(it.name, it.url) } else emptyList(),
    )
}
