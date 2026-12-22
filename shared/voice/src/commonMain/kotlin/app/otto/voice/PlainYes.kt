package app.otto.voice

internal enum class PlainYes(private val yeses: Set<String>) {
    SendFeedback(
        setOf(
            "send it", "yes send it", "yeah send it", "yep send it", "please send it", "yes please send it", "sure send it",
            "okay", "ok", "yup", "send that", "yes send that", "go ahead", "yeah go ahead", "sounds good",
        ),
    ),
    ClearCodes(
        setOf(
            "clear it", "clear them", "clear the codes", "yes clear it", "yes clear them", "yeah clear it", "yeah clear them",
            "please clear them", "yes do it", "yeah do it", "okay", "ok", "yup", "go ahead", "yeah go ahead", "yes go ahead",
        ),
    ),
    DeleteService(
        setOf(
            "delete it", "yes delete it", "yeah delete it", "please delete it", "remove it", "yes remove it", "yeah remove it",
            "yes do it", "yeah do it", "okay", "ok", "yup", "go ahead", "yeah go ahead", "yes go ahead",
        ),
    ),
    SetServiceInterval(
        setOf(
            "change it", "yes change it", "yeah change it", "please change it", "set it", "yes set it", "save it", "yes save it",
            "yeah save it", "yes do it", "yeah do it", "okay", "ok", "yup", "go ahead", "yeah go ahead", "yes go ahead",
        ),
    ),
    DeleteCar(DeleteService.yeses),
    DeleteCalls(DeleteService.yeses + setOf("delete them", "yes delete them", "yeah delete them", "delete them all", "yes delete them all", "yeah delete them all")),
    ForgetAll(
        setOf(
            "forget it all", "yes forget it all", "yeah forget it all", "yes forget everything", "yeah forget everything", "yes do it", "yeah do it",
            "okay", "ok", "yup", "go ahead", "yeah go ahead", "yes go ahead",
        ),
    ),
    SetVin(
        setOf(
            "save it", "yes save it", "yeah save it", "please save it", "correct", "yes correct", "thats correct", "yes thats correct", "thats right",
            "yes thats right", "yeah thats right", "yes do it", "yeah do it", "okay", "ok", "yup", "go ahead", "yeah go ahead", "yes go ahead",
        ),
    ),
    ForgetAdapter(
        setOf(
            "yes forget it", "yeah forget it", "yes please forget it", "yes do it", "yeah do it", "okay", "ok", "yup",
            "go ahead", "yeah go ahead", "yes go ahead",
        ),
    ),
    StopRemembering(
        setOf(
            "turn it off", "yes turn it off", "yeah turn it off", "please turn it off", "yes stop remembering", "yes do it", "yeah do it",
            "okay", "ok", "yup", "go ahead", "yeah go ahead", "yes go ahead",
        ),
    ),
    ;

    fun heard(said: String?): Boolean {
        val words = said?.let(::spokenWords) ?: return false
        if (words.any(holdsBack::contains)) return false
        return ConsultPhrases.isPlainYes(said) || words.joinToString(" ") in yeses
    }

    private companion object {
        val holdsBack = setOf("but", "dont", "not", "later", "wait")
    }
}
