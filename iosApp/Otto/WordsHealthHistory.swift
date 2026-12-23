// CONSTRAINT: tools/words/swift_words.py writes this file from androidApp/src/main/res/values/strings_health_history.xml,
// and repo_check fails when they differ. Change a word in strings_health_history.xml, then rerun the script.

extension Words {
    static let healthHistory = "Health history"
    static func healthLastMonths(_ a1: some CustomStringConvertible) -> String { "\(a1), last 6 months" }
    static func healthSince(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible) -> String { "\(a1), since \(a2)" }
    static func healthNoCodesSince(_ a1: some CustomStringConvertible) -> String { "No codes since \(a1)" }
    static func healthCodesSince(_ count: some BinaryInteger, _ a2: some CustomStringConvertible) -> String { count == 1 ? "\(count) code on since \(a2)" : "\(count) codes on, the first since \(a2)" }
    static func healthNoteClear(_ a1: some CustomStringConvertible) -> String { "All clear on the last scan, \(a1)." }
    static func healthNoteStillChecking(_ a1: some CustomStringConvertible, _ a2: some BinaryInteger, _ a3: some BinaryInteger) -> String { "No codes on the last scan, \(a1), but only \(a2) of \(a3) monitors are ready. Drive for a few days, then scan again." }
    static func healthNoteNoMonitors(_ a1: some CustomStringConvertible) -> String { "No codes on the last scan, \(a1). The car lists no readiness monitors, so a problem could still be hidden." }
    static func healthNoteCodes(_ a1: some CustomStringConvertible) -> String { "Found on the last scan, \(a1)." }
    static func healthNoteLight(_ a1: some CustomStringConvertible) -> String { "The last scan, \(a1), found the engine light on but no codes." }
    static func healthNoteNotRead(_ a1: some CustomStringConvertible) -> String { "The last scan, \(a1), could not read everything. Scan again." }
    static func healthNoteCleared(_ a1: some CustomStringConvertible) -> String { "The codes were cleared \(a1). Scan again to check." }
    static func healthNoteNotCleared(_ a1: some CustomStringConvertible) -> String { "The last clear, \(a1), was not confirmed. Scan again to check." }
    static let healthOnNow = "On now"
    static func healthFixed(_ a1: some CustomStringConvertible) -> String { "Fixed \(a1)" }
    static func healthLastSeen(_ a1: some CustomStringConvertible) -> String { "Last seen \(a1)" }
    static func healthAbout(_ a1: some CustomStringConvertible) -> String { "about \(a1)" }
    static func healthMore(_ a1: some BinaryInteger) -> String { "And \(a1) more" }
    static let healthLight = "Engine light"
    static func healthLightOn(_ count: some BinaryInteger) -> String { count == 1 ? "On once" : "On \(count) times" }
    static let healthScans = "Scans"
    static func healthSpokenScans(_ count: some BinaryInteger) -> String { count == 1 ? "\(count) scan" : "\(count) scans" }
    static let healthRepair = "Repair"
    static let healthRepairs = "Repairs"
    static let healthEarlier = "Earlier"
    static let healthSpokenOn = "On"
    static func healthSpokenDay(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible) -> String { "\(a1) \(a2)" }
    static func healthSpokenDays(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible, _ a3: some CustomStringConvertible) -> String { "\(a1) \(a2) to \(a3)" }
    static func healthStayedAway(_ a1: some CustomStringConvertible) -> String { "Fixed it. \(a1) stayed away." }
    static func healthCameBack(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible) -> String { "Didn't fix it. \(a1) came back \(a2)." }
    static func healthCameBackLater(_ a1: some CustomStringConvertible, _ a2: some CustomStringConvertible) -> String { "It worked at first. \(a1) came back \(a2)." }
    static let healthYouSaidWorked = "You said it worked."
    static let healthYouSaidFailed = "You said it didn't work."
    static let healthTooSoon = "Too soon to tell."
    static let healthTooSoonScans = "Too soon to tell. Otto checks it with each scan."
}
