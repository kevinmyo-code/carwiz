// CONSTRAINT: tools/words/swift_words.py writes this file from androidApp/src/main/res/values/strings_share.xml,
// and repo_check fails when they differ. Change a word in strings_share.xml, then rerun the script.

extension Words {
    static let shareHistory = "Share car history"
    static let shareHistoryLine = "A report for a buyer"
    static let shareIntro = "A report for a buyer. You choose what it shows."
    static let shareShow = "Show to the buyer"
    static let shareVinSwitch = "VIN"
    static let shareVinHelp = "So a buyer can match the report to the car"
    static let shareDetailsSwitch = "Details"
    static let shareDetailsHelp = "Cost, who did the work, and your note on each entry"
    static let shareHealthSwitch = "Health history"
    static let shareHealthHelp = "Codes the car had, repairs, and whether they worked"
    static let shareBuyerSees = "What the buyer sees"
    static let sharePageLabel = "Car history report"
    static func shareVin(_ a1: some CustomStringConvertible) -> String { "VIN \(a1)" }
    static let shareVinHidden = "VIN not shown"
    static func shareSharedOn(_ a1: some CustomStringConvertible) -> String { "Shared \(a1)" }
    static func shareJoinedTwo(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible) -> String { "\(a1) · \(a2)" }
    static func shareDoneBy(_ a1: some CustomStringConvertible) -> String { "Done by \(a1)" }
    static func shareMore(_ count: some BinaryInteger) -> String { count == 1 ? "and \(count) more" : "and \(count) more" }
    static let sharePageEmpty = "No scans or entries yet"
    static let shareMakePdf = "Make PDF"
    static func sharePdfName(_ a1: some CustomStringConvertible) -> String { "\(a1) history.pdf" }
    static func sharePdfSubject(_ a1: some CustomStringConvertible) -> String { "\(a1) car history" }
    static func sharePdfFoot(_ a1: some BinaryInteger, _ a2: some BinaryInteger) -> String { "Made with Otto · Page \(a1) of \(a2)" }
    static let sharePdfFailed = "Could not make the PDF. Try again."
    static let shareScan = "Share scan"
    static let shareScanLine = "A PDF for a mechanic"
    static let shareScanIntro = "A PDF of the last scan. You choose what it shows."
    static let shareScanShow = "Show to the mechanic"
    static let shareScanVinHelp = "So a mechanic can look up parts and bulletins for your exact car"
    static let shareScanGuessSwitch = "Otto's guess"
    static let shareScanGuessHelp = "What Otto thinks is wrong, kept apart from what the car reported"
    static let shareScanMechanicSees = "What the mechanic sees"
    static let shareScanPageLabel = "Vehicle scan report"
    static func shareScanScanned(_ a1: some CustomStringConvertible) -> String { "Scanned \(a1)" }
    static func shareScanMilesCar(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible) -> String { "\(a1), read from the car \(a2)" }
    static func shareScanMilesTold(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible) -> String { "\(a1), from the owner \(a2)" }
    static func shareScanMilesEstimated(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible) -> String { "About \(a1), estimated \(a2)" }
    static let shareScanLight = "Check engine light"
    static let shareScanLightOn = "On"
    static let shareScanLightOff = "Off"
    static let shareScanNotRead = "Not read"
    static func shareScanCodesNoAnswer(_ a1: some CustomStringConvertible) -> String { "The car gave no answer for \(a1) codes." }
    static func shareScanCodesNotRead(_ a1: some CustomStringConvertible) -> String { "The \(a1) codes did not read." }
    static let shareScanMakerCode = "Maker-specific code with no public meaning in Otto's list."
    static let shareScanBmwNotRead = "The BMW engine codes did not read."
    static let shareScanBmwUnlisted = "BMW engine code with no meaning in Otto's list."
    static func shareScanFrame(_ a1: some CustomStringConvertible) -> String { "Freeze frame for \(a1)" }
    static func shareScanFrameRead(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible) -> String { "Saved by the car when \(a1) set. Read \(a2)." }
    static let shareScanNoFrame = "The car saved no freeze frame."
    static let shareScanFrameNotRead = "The freeze frame did not read."
    static let shareScanMonitors = "Readiness monitors"
    static let shareScanMonitorsNotRead = "The readiness monitors did not read."
    static let shareScanNoMonitors = "The car listed no readiness monitors."
    static func shareScanLastClear(_ a1: some CustomStringConvertible) -> String { "Codes last cleared with Otto \(a1)" }
    static let shareScanGuessHead = "Otto's guess, not from the car"
    static let shareScanGuessNote = "From a call between the owner and Otto, an AI assistant. Not tested on the car."
    static func shareScanGuessOrder(_ a1: some CustomStringConvertible) -> String { "Most likely first: \(a1)" }
    static let shareScanSource = "Read from the car through its OBD port. Code meanings come from code lists, not from the car."
    static func shareScanPdfName(_ a1: some CustomStringConvertible) -> String { "\(a1) scan.pdf" }
    static func shareScanPdfSubject(_ a1: some CustomStringConvertible) -> String { "\(a1) scan report" }
    static func shareVinRead(_ a1: some CustomStringConvertible) -> String { "VIN \(a1), read from the car" }
    static let shareVinMissing = "No VIN saved"
    static func shareScans(_ count: some BinaryInteger, _ a2: some CustomStringConvertible) -> String { count == 1 ? "\(count) saved scan, \(a2)" : "\(count) saved scans since \(a2)" }
    static let shareNoScans = "Otto has not scanned this car"
    static func shareLeftOut(_ a1: some CustomStringConvertible) -> String { "The seller chose not to show: \(a1)." }
    static let shareLeftOutVin = "the VIN"
    static let shareLeftOutHealth = "the health history"
    static let shareLeftOutDetails = "costs, shops, and notes"
    static func shareSealed(_ a1: some CustomStringConvertible) -> String { "Sealed by Otto. To check that nobody changed this file, open \(a1) and pick it." }
    static let shareNotSealed = "Not sealed. Otto could not reach its server, so nobody can check this copy for changes."
    static let shareHealthHead = "Health"
    static func shareHealthChecking(_ a1: some CustomStringConvertible, _ a2: some BinaryInteger, _ a3: some BinaryInteger) -> String { "No codes on the last scan, \(a1), but only \(a2) of \(a3) monitors were ready. A problem could still be hidden." }
    static func shareHealthNotRead(_ a1: some CustomStringConvertible) -> String { "The last scan, \(a1), could not read everything." }
    static func shareHealthCleared(_ a1: some CustomStringConvertible) -> String { "The codes were cleared \(a1). Otto has not scanned the car since." }
    static func shareHealthNotCleared(_ a1: some CustomStringConvertible) -> String { "The last clear, \(a1), was not confirmed. Otto has not scanned the car since." }
    static let shareOwnerSaidWorked = "The owner said it worked."
    static let shareOwnerSaidFailed = "The owner said it didn't work."
    static func shareRepair(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible, _ a3: some CustomStringConvertible) -> String { "\(a1). \(a2). \(a3)" }
    static let shareMaintenanceHead = "Maintenance and codes"
    static let shareMaintenanceNote = "Otto did not check the entries that say Added by the owner. The codes came from the car."
    static let shareAddedByOwner = "Added by the owner"
    static let shareMaking = "Making it"
    static let shareMakeSpreadsheet = "Make spreadsheet"
    static let shareOnlyPdfSealed = "Otto seals the PDF, so a buyer can check that nobody changed it. The spreadsheet has no seal."
    static let shareUnsealedNotice = "Otto couldn't seal this PDF. Make it again when you're online."
    static func shareSpreadsheetName(_ a1: some CustomStringConvertible) -> String { "\(a1) history.csv" }
    static let shareSpreadsheetFailed = "Could not make the spreadsheet. Try again."
    static let shareColumnSource = "Source"
    static let shareColumnDetails = "Details"
    static let shareSourceCar = "Car"
    static let shareSourceOwner = "Owner"
}
