// CONSTRAINT: tools/words/swift_words.py writes this file from androidApp/src/main/res/values/strings_trouble_code.xml,
// and repo_check fails when they differ. Change a word in strings_trouble_code.xml, then rerun the script.

extension Words {
    static let openTroubleCode = "Open trouble code"
    static let codeCauses = "Common causes"
    static let codeFix = "Fix"
    static func codeFixCost(_ a1: some BinaryInteger, _ a2: some BinaryInteger) -> String { "Usually $\(a1.formatted()) to $\(a2.formatted()) in the US" }
    static func codeAlsoCovers(_ a1: some CustomStringConvertible) -> String { "Also covers \(a1)" }
    static let codeTest = "DIY test"
    static func codeTestStepsLeft(_ count: some BinaryInteger) -> String { count == 1 ? "\(count) step left" : "\(count) steps left" }
    static func codeTestNotWarm(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible) -> String { "Engine at \(a1). Warm it to \(a2) first." }
    static let codeBulletins = "Repair bulletins"
    static let codeOwnerReports = "Owner reports"
    static let codeNoPlaybook = "No repair notes for this code. Call Otto to look deeper."
    static let codeDeeperLook = "Deeper look"
    static let codeDeeperLookAbout = "Call Otto about this code"
    static let codeWhenSet = "Freeze frame"
}
