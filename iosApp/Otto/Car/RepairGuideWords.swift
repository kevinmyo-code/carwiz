import Foundation

enum RepairGuideWords {
    static let title = "Repair guides"
    static let none = "No checked repair guides for this car yet."
    static let askOtto = "Call Otto and ask, and Otto walks you through a guide one step at a time."
    static let signs = "What it fixes"
    static let cautions = "Before you start"
    static let tools = "Tools"
    static let parts = "Parts"
    static let steps = "Steps"
    static let source = "Source"
    static let noTools = "None named"
    static let noParts = "None"

    static func count(_ guides: Int) -> String {
        guides == 1 ? "1 do-it-yourself guide for this car" : "\(guides) do-it-yourself guides for this car"
    }

    static func effort(_ guide: RepairGuide) -> String {
        "\(difficulty(guide.difficulty)), \(guide.time)"
    }

    private static func difficulty(_ difficulty: RepairGuide.Difficulty) -> String {
        switch difficulty {
        case .easy, .moderate:
            return difficulty.rawValue
        case .hard:
            return "Hard, a shop may be the better call"
        }
    }
}
