// CONSTRAINT: tools/words/swift_words.py writes this file from androidApp/src/main/res/values/strings_car_checks.xml,
// and repo_check fails when they differ. Change a word in strings_car_checks.xml, then rerun the script.

extension Words {
    static let checkCar = "Check this car"
    static let recalls = "Recalls and complaints"
    static let recallsAbout = "What the US safety agency has on this model"
    static let ownTests = "The car's own tests"
    static let ownTestsAbout = "Misfire counts and system checks"
    static let leakCheck = "Find a fluid leak"
    static let leakCheckAbout = "Match the drip, then see where to look"
    static let editDetails = "Edit details"
    static let recallsLoading = "Checking the safety agency's records."
    static func recallsCount(_ count: some BinaryInteger) -> String { count == 1 ? "\(count) recall for this model" : "\(count) recalls for this model" }
    static let recallsNone = "None listed for this model"
    static let recallsNoneLine = "That doesn't mean your car has none. A dealer can check your VIN to be sure."
    static let recallsNotEveryCar = "Not every car of this model is included. Check your VIN to see if yours is. A dealer does the repair for free."
    static let recallsCheckVin = "Check your VIN at NHTSA"
    static func recallsStale(_ a1: some CustomStringConvertible) -> String { "The agency didn't answer just now, so this is from \(a1). A newer recall may be missing." }
    static let recallParkIt = "Don't drive it until it's fixed."
    static let recallParkOutside = "Park it outside, away from buildings, until it's fixed."
    static let recallWrong = "What's wrong"
    static let recallRisk = "The risk"
    static let recallFix = "The fix"
    static let recallOverTheAir = "Fixed by a software update over the air."
    static func recallReported(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible) -> String { "Reported \(a1) · Campaign \(a2)" }
    static func recallFiledUnder(_ a1: some CustomStringConvertible) -> String { "Filed under \(a1)" }
    static let complaints = "Owner complaints"
    static func complaintsTotal(_ count: some BinaryInteger, _ a1: some BinaryInteger) -> String { count == 1 ? "Owners filed \(a1.formatted()) complaint about this model. Nobody has checked it, and it doesn't say what's wrong with your car." : "Owners filed \(a1.formatted()) complaints about this model. Nobody has checked them, and they don't say what's wrong with your car." }
    static let complaintsNone = "Owners filed no complaints about this model."
    static func complaintsCount(_ count: some BinaryInteger, _ a1: some BinaryInteger) -> String { count == 1 ? "\(a1.formatted()) complaint" : "\(a1.formatted()) complaints" }
    static func complaintsCrashes(_ count: some BinaryInteger, _ a1: some BinaryInteger) -> String { count == 1 ? "\(a1.formatted()) crash" : "\(a1.formatted()) crashes" }
    static func complaintsFires(_ count: some BinaryInteger, _ a1: some BinaryInteger) -> String { count == 1 ? "\(a1.formatted()) fire" : "\(a1.formatted()) fires" }
    static func complaintsInjuries(_ count: some BinaryInteger, _ a1: some BinaryInteger) -> String { count == 1 ? "\(a1.formatted()) injury" : "\(a1.formatted()) injuries" }
    static func complaintsDeaths(_ count: some BinaryInteger, _ a1: some BinaryInteger) -> String { count == 1 ? "\(a1.formatted()) death" : "\(a1.formatted()) deaths" }
    static func recallsNeedDetails(_ a1: some CustomStringConvertible) -> String { "Otto needs the \(a1) first." }
    static func listAnd(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible) -> String { "\(a1) and \(a2)" }
    static func recallsNotMatched(_ a1: some CustomStringConvertible) -> String { "The agency lists no \(a1). It may use another name, or the car isn't sold in the US. This doesn't mean there are no recalls." }
    static let recallsUnavailable = "Couldn't get the records just now. This doesn't mean there are no recalls."
    static func recallsSource(_ a1: some CustomStringConvertible) -> String { "From NHTSA, the US safety agency. Read \(a1)." }
    static let ownTestsLine = "Checks the car runs on itself as you drive."
    static let ownTestsReading = "Reading the car's tests."
    static let ownTestsReadAgain = "Read again"
    static let ownTestsMisfires = "Misfires"
    static func ownTestsCylinder(_ a1: some BinaryInteger) -> String { "Cylinder \(a1)" }
    static let ownTestsAllCylinders = "All cylinders"
    static func ownTestsThisDrive(_ a1: some BinaryInteger) -> String { "\(a1.formatted()) this drive" }
    static func ownTestsLastTen(_ a1: some BinaryInteger) -> String { "\(a1.formatted()) on average over the last ten" }
    static let ownTestsNotCounted = "Not counted"
    static let ownTestsSystem = "System tests"
    static func ownTestsLimits(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible) -> String { "Limit \(a1) to \(a2)" }
    static func ownTestsLowest(_ a1: some CustomStringConvertible) -> String { "Limit \(a1) or more" }
    static func ownTestsHighest(_ a1: some CustomStringConvertible) -> String { "Limit \(a1) or less" }
    static let ownTestsFailed = "Failed"
    static let ownTestsClose = "Close to the limit"
    static let ownTestsPassed = "Passed"
    static let ownTestsNotRun = "Not run yet"
    static func ownTestsNotRead(_ a1: some CustomStringConvertible) -> String { "Couldn't read: \(a1)" }
    static let ownTestsOlderCar = "This car is too old to share its test results."
    static let ownTestsNone = "This car doesn't share its test results."
    static let leakCheckQuestion = "What does the drip look like?"
    static let leakCheckHelp = "Slide clean cardboard under the car overnight and look at the spots."
    static let leakCheckPlaces = "Where to look on this car"
    static let leakCheckNoPlaces = "Otto has no checked spots for this fluid on this car."
    static let leakCheckOpenGuide = "Open the repair guide"
    static let portHead = "Where to plug it in"
    static func portFound(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible) -> String { "On the \(a1), the port is \(a2)." }
    static func portNotStandard(_ a1: some CustomStringConvertible) -> String { "This car has no standard port. It has \(a1), so an adapter can't read it." }
    static func portNotChecked(_ a1: some CustomStringConvertible) -> String { "Otto hasn't checked this car. It's usually \(a1)" }
    static func portUsual(_ a1: some CustomStringConvertible) -> String { "It's usually \(a1)" }
    static let adaptersThatWork = "Adapters that work"
    static func adaptersPrice(_ a1: some BinaryInteger, _ a2: some CustomStringConvertible) -> String { "About $\(a1). It \(a2)." }
    static func adaptersNote(_ a1: some CustomStringConvertible) -> String { "Prices from \(a1). Cheap ELM327 clones work with limits: they are slower and may miss data." }
}
