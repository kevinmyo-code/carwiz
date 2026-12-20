package app.otto.ios

import app.otto.obd.CodeMeaning
import app.otto.obd.CodeMeanings
import app.otto.obd.DtcCode

sealed class CodeMeaningView

class KnownMeaningView internal constructor(val text: String) : CodeMeaningView()

class MakerListedMeaningView internal constructor(val text: String, val family: String) : CodeMeaningView()

object MakerSpecificMeaningView : CodeMeaningView()

object UnknownMeaningView : CodeMeaningView()

internal fun codeMeaningView(code: DtcCode, make: String?): CodeMeaningView = when (val meaning = CodeMeanings.of(code, make)) {
    is CodeMeaning.Known -> KnownMeaningView(meaning.text)
    is CodeMeaning.MakerKnown -> MakerListedMeaningView(meaning.text, meaning.family.said)
    is CodeMeaning.MakerSpecific -> MakerSpecificMeaningView
    CodeMeaning.Unknown -> UnknownMeaningView
}
