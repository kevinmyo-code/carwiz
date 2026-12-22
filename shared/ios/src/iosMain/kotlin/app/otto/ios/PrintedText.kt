package app.otto.ios

import app.otto.model.printedVin

object PrintedText {
    fun vin(lines: List<String>): String? = printedVin(lines)?.value
}
