// CONSTRAINT: tools/words/swift_words.py writes this file from androidApp/src/main/res/values/strings_car_check.xml,
// and repo_check fails when they differ. Change a word in strings_car_check.xml, then rerun the script.

extension Words {
    static let checkTitle = "Which car is it?"
    static let checkWhere = "The VIN is on the dashboard by the windshield, and on the driver's door sticker."
    static let checkBuying = "I might buy it"
    static let checkHelping = "Just helping"
    static let checkVinHelp = "17 letters and digits"
    static let checkLookUp = "Look it up"
    static let checkRead = "Read it with the adapter"
    static let checkReadAgain = "Read it again"
    static let checkOnCall = "Read Otto the VIN, or ask him to read the car. What he finds shows here."
    static let checkLookingUp = "Looking up the VIN."
    static func checkOwnCar(_ a1: some CustomStringConvertible) -> String { "That's your \(a1). It's already in your garage." }
    static func checkOwnCarRead(_ a1: some CustomStringConvertible) -> String { "That's your \(a1)" }
    static let checkOwnCarReadLine = "It's in your garage, so Otto saved the read there."
    static func checkLastInOwnCar(_ a1: some CustomStringConvertible) -> String { "The adapter was last in your \(a1)" }
    static let checkLastInOwnCarLine = "Is it in the car you're checking now? If not, plug it in there first."
    static let checkInThisCar = "Yes, read it"
    static let checkNotInThisCar = "No"
    static let checkNoneNamed = "Which one is the adapter?"
    static let checkNoneNamedLine = "Bluetooth devices are nearby, but none is named like an OBD adapter. Pick yours, then come back."
    static let checkPickAdapter = "Pick the adapter"
    static let checkNotFinished = "The read didn't finish."
    static let checkNotFinishedLine = "Keep the adapter plugged in and the ignition on, then try again."
    static let checkAnother = "Check a different car"
    static let checkVinsDiffer = "The VINs don't match"
    static let checkVinsDifferLine = "Check your typing first. If it's right, a computer may have been swapped, or the papers are for another car."
    static let checkYouTyped = "You typed"
    static let checkCarSays = "The car says"
    static let checkFixVin = "Fix what I typed"
    static let checkCompareBuying = "Compare both with the dashboard plate, the door sticker, and the title. Don't pay until they all agree."
    static let checkCompareHelping = "Compare both with the dashboard plate and the door sticker."
    static let checkPermanent = "A cleared code left its record"
    static func checkPermanentLine(_ a1: some CustomStringConvertible) -> String { "\(a1). The car hasn't confirmed a fix. Ask why the codes were cleared, and get it inspected before you pay." }
    static let checkJustCleared = "Codes were just cleared"
    static func checkClearedDistance(_ a1: some CustomStringConvertible) -> String { "Codes cleared \(a1) ago" }
    static func checkClearedDrives(_ count: some BinaryInteger) -> String { count == 1 ? "Codes cleared \(count) drive ago" : "Codes cleared \(count) drives ago" }
    static let checkClearedLine = "A fault could be hiding. Ask why they were cleared, and get it inspected before you pay."
    static func checkActive(_ count: some BinaryInteger) -> String { count == 1 ? "\(count) trouble code" : "\(count) trouble codes" }
    static let checkActiveBuying = "The car reports a fault now. Find out what the repair costs before you pay."
    static let checkActiveHelping = "The car reports a fault now. Otto can help you work out why."
    static func checkPending(_ count: some BinaryInteger) -> String { count == 1 ? "\(count) pending code" : "\(count) pending codes" }
    static let checkPendingLine = "The car noticed something and hasn't confirmed it yet."
    static let checkCodesNotReadLine = "The car answered, but its stored codes didn't come through. That isn't an all-clear, so read it again."
    static let checkVinUnknown = "VIN not recognized"
    static let checkVinUnknownTyped = "The lookup has no car with this VIN. Check each character on the dashboard plate."
    static let checkVinUnknownRead = "The car gave this VIN, but the lookup has no car with it."
    static let checkLookupFailed = "VIN lookup failed"
    static let checkLookupFailedLine = "Otto got no answer about this VIN. Check your signal, then try again."
    static func checkRecalls(_ count: some BinaryInteger) -> String { count == 1 ? "\(count) recall to check" : "\(count) recalls to check" }
    static func checkRecallsLine(_ count: some BinaryInteger, _ a2: some CustomStringConvertible) -> String { count == 1 ? "\(count) recall covers some \(a2). NHTSA's site says if this one still needs it." : "They cover some \(a2). NHTSA's site says if this one still needs any." }
    static let checkLooking = "Checking for recalls"
    static func checkLookingLine(_ a1: some CustomStringConvertible) -> String { "Otto is looking up \(a1)." }
    static let checkNothing = "Nothing found so far"
    static let checkNothingReadBuying = "No codes in the car, and no recalls listed for this model. A fault can still hide, so get it inspected before you pay."
    static let checkNothingReadHelping = "No codes in the car, and no recalls listed for this model. A fault can still hide."
    static let checkNothingVin = "No recalls listed for this model. Otto hasn't read the car itself yet."
    static let checkNothingPartlyRead = "No codes in the car, but some checks are missing. This isn't an all-clear."
    static let checkNothingPartlyVin = "Otto hasn't read the car, and a lookup is missing. This isn't an all-clear."
    static let checkVinSays = "What the VIN says"
    static let checkTrim = "Trim"
    static let checkAdSame = "Does the ad say the same?"
    static let checkPlugIn = "Plug in the adapter to read its codes, mileage, and VIN. Otto never clears its codes."
    static let checkCodesNow = "Codes now"
    static let checkStoredCodes = "Stored codes"
    static let checkNoCodes = "None"
    static let checkSelfChecks = "Self-checks"
    static func checkSelfChecksLeft(_ a1: some BinaryInteger, _ a2: some BinaryInteger) -> String { "\(a1) of \(a2) not finished" }
    static let checkSelfChecksDone = "All finished"
    static let checkSelfChecksNone = "The car doesn't report any"
    static let checkLastCleared = "Codes cleared"
    static func checkAgo(_ a1: some CustomStringConvertible) -> String { "\(a1) ago" }
    static func checkOverAgo(_ a1: some CustomStringConvertible) -> String { "Over \(a1) ago" }
    static func checkDrives(_ count: some BinaryInteger) -> String { count == 1 ? "\(count) drive" : "\(count) drives" }
    static let checkMileage = "Mileage"
    static let checkMileageMissing = "The car doesn't share it"
    static let checkVinMatches = "Matches what you typed"
    static let checkVinDiffers = "Not what you typed"
    static func checkReports(_ a1: some CustomStringConvertible) -> String { "Reports on \(a1)" }
    static let checkRecallsRow = "Recalls"
    static let checkRecallsSome = "Recalls cover some of these, maybe not this one."
    static func checkComplaints(_ count: some BinaryInteger, _ a1: some BinaryInteger) -> String { count == 1 ? "\(a1.formatted()) complaint" : "\(a1.formatted()) complaints" }
    static let checkReportsFailed = "Otto couldn't look up recalls and complaints."
    static let checkReportsMissing = "NHTSA lists nothing under this name, so Otto can't count its recalls."
    static let checkBeforePay = "Before you pay"
    static let checkSiteRecalls = "Recalls on this exact car"
    static let checkSiteRecallsLine = "NHTSA, free"
    static let checkSiteTheft = "Theft and salvage"
    static let checkSiteTheftLine = "NICB, free"
    static let checkSiteTitle = "Title history"
    static let checkSiteTitleLine = "VinAudit, paid"
    static let checkSiteNote = "You type the VIN there. Otto doesn't send it."
}
