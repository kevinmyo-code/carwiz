package app.otto.obd

object MakerCodeList {
    val licenseParagraphs: List<String> = dtcDatabaseLicense.trim().split("\n\n").map { it.replace('\n', ' ') }
}
