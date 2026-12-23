// CONSTRAINT: tools/words/swift_words.py writes this file from androidApp/src/main/res/values/strings_trouble_code.xml,
// and repo_check fails when they differ. Change a word in strings_trouble_code.xml, then rerun the script.

extension Words {
    static let openTroubleCode = "Open trouble code"
    static let codeCauses = "What usually causes it"
    static let codeFix = "The fix"
    static func codeFixCost(_ a1: some BinaryInteger, _ a2: some BinaryInteger) -> String { "Usually $\(a1.formatted()) to $\(a2.formatted()) in the US" }
    static func codeAlsoCovers(_ a1: some CustomStringConvertible) -> String { "Also covers \(a1)" }
    static let codeTest = "Test it yourself"
    static func codeTestStepsLeft(_ count: some BinaryInteger) -> String { count == 1 ? "\(count) step left" : "\(count) steps left" }
    static func codeTestNotWarm(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible) -> String { "Engine at \(a1). Warm it to \(a2) first." }
    static let codeBulletins = "Repair bulletins"
    static let codeOwnerReports = "What owners report"
    static let codeNoPlaybook = "Otto has no repair notes for this code. Call him and he can look deeper."
    static let codeDeeperLook = "Take a deeper look"
    static let codeDeeperLookAbout = "Otto calls and digs into this code."
    static let codeWhenSet = "When the code set"
}
