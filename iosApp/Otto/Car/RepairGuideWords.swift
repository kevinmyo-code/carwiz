import Foundation

enum RepairGuideWords {
    static let title = Words.repairGuides
    static let none = Words.repairGuidesNone
    static let askOtto = Words.repairGuidesAskOtto
    static let signs = Words.repairGuideSigns
    static let cautions = Words.repairGuideCautions
    static let tools = Words.repairGuideTools
    static let parts = Words.repairGuideParts
    static let steps = Words.repairGuideSteps
    static let source = Words.repairGuideSource
    static let noTools = Words.repairGuideNoTools
    static let noParts = Words.repairGuideNoParts

    static func count(_ guides: Int) -> String {
        Words.repairGuidesCount(guides)
    }

    static func effort(_ guide: RepairGuide) -> String {
        "\(difficulty(guide.difficulty)), \(guide.time)"
    }

    private static func difficulty(_ difficulty: RepairGuide.Difficulty) -> String {
        switch difficulty {
        case .easy:
            return Words.repairGuideEasy
        case .moderate:
            return Words.repairGuideModerate
        case .hard:
            return Words.repairGuideHard
        }
    }
}
