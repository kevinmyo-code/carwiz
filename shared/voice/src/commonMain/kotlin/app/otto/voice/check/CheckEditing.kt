package app.otto.voice.check

import app.otto.voice.VinLookup

enum class HeadlineFix { LookUpAgain, FixVin }

fun CarCheck.canEdit(callLive: Boolean): Boolean = !callLive && !step.isBusy

fun CarCheck.Known.canFixMismatch(callLive: Boolean): Boolean = canEdit(callLive) && entry == null

enum class LookupTrouble { NoAnswer, NoSuchVin }

val CarCheck.Known.troubleUnderHeadline: LookupTrouble?
    get() = when (guest.vin?.lookup) {
        is VinLookup.Failed -> LookupTrouble.NoAnswer.takeUnless { headline is CheckHeadline.LookupFailed }
        VinLookup.UnknownVin -> LookupTrouble.NoSuchVin.takeUnless { headline == CheckHeadline.VinUnknown }
        is VinLookup.Decoded, null -> null
    }

fun CarCheck.Known.headlineFix(callLive: Boolean): HeadlineFix? = when {
    !canEdit(callLive) -> null
    headline is CheckHeadline.LookupFailed -> HeadlineFix.LookUpAgain
    headline == CheckHeadline.VinUnknown && guest.given != null -> HeadlineFix.FixVin
    else -> null
}
