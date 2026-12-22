package app.otto.ios

import app.otto.model.printedSheet
import app.otto.model.printedVin

object PrintedText {
    fun vin(lines: List<String>): String? = printedVin(lines)?.value

    fun sheet(lines: List<String>): ReadSheetView = ReadSheetView(printedSheet(lines))
}
