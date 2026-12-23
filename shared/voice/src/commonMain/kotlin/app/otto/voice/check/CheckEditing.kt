package app.otto.voice.check

enum class HeadlineFix { LookUpAgain, FixVin }

fun CarCheck.canEdit(callLive: Boolean): Boolean = !callLive && !step.isBusy

fun CarCheck.Known.canFixMismatch(callLive: Boolean): Boolean = canEdit(callLive) && entry == null

fun CarCheck.Known.headlineFix(callLive: Boolean): HeadlineFix? = when {
    !canEdit(callLive) -> null
    headline is CheckHeadline.LookupFailed -> HeadlineFix.LookUpAgain
    headline == CheckHeadline.VinUnknown && guest.given != null -> HeadlineFix.FixVin
    else -> null
}
