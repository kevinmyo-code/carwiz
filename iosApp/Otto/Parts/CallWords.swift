enum CallWords {
    static let start = "Call Otto"
    static let back = "Return to call"
    static let aboutAnother = "About another car"

    static func call(live: Bool) -> String {
        live ? back : start
    }

    static func about(_ name: String) -> String {
        "About \(name)"
    }
}
