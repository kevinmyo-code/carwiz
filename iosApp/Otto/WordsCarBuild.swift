// CONSTRAINT: tools/words/swift_words.py writes this file from androidApp/src/main/res/values/strings_car_build.xml,
// and repo_check fails when they differ. Change a word in strings_car_build.xml, then rerun the script.

extension Words {
    static let buildCard = "How it was built"
    static let buildPlant = "Built in"
    static let buildPower = "Power"
    static func buildPowerWhenNew(_ a1: some BinaryInteger) -> String { "\(a1) hp when new" }
    static let buildDrive = "Drive"
    static let buildCab = "Cab"
    static let buildGearbox = "Gearbox"
    static let buildNotInVin = "Not in the VIN"
    static let driveFrontWheel = "Front-wheel drive"
    static let driveRearWheel = "Rear-wheel drive"
    static let driveAllWheel = "All-wheel drive"
    static let driveFourWheel = "Four-wheel drive"
    static let cabRegular = "Regular cab"
    static let cabExtended = "Extended cab"
    static let cabCrew = "Crew cab"
    static let cabMega = "Mega cab"
    static let gearboxAutomatic = "Automatic"
    static let gearboxManual = "Manual"
    static let gearboxCvt = "CVT"
    static let gearboxDualClutch = "Dual-clutch"
    static let gearboxAutomatedManual = "Automated manual"
    static func gearboxSpeeds(_ a1: some CustomStringConvertible, _ a2: some BinaryInteger) -> String { "\(a1), \(a2)-speed" }
    static func engineLitersKind(_ a1: Double, _ a2: some CustomStringConvertible) -> String { "\(String(format: "%.1f", a1)) L \(a2)" }
    static func buildOffer(_ a1: some CustomStringConvertible) -> String { "Otto looked up your \(a1)" }
    static let buildOfferUnnamed = "Otto looked up your car"
    static func buildOfferPlant(_ a1: some CustomStringConvertible) -> String { "Built in \(a1). Call him to hear the rest." }
    static func buildOfferPower(_ a1: some BinaryInteger) -> String { "\(a1) hp when new. Call him to hear the rest." }
}
