import Foundation
import OttoShared

struct RepairGuide: Identifiable {
    enum Difficulty: String {
        case easy = "Easy"
        case moderate = "Moderate"
        case hard = "Hard"
    }

    let id: String
    let title: String
    let signs: String
    let difficulty: Difficulty
    let time: String
    let tools: [String]
    let parts: [String]
    let steps: [String]
    let cautions: [String]
    let source: URL
}

extension RepairGuide {
    init(view: RepairGuideView) {
        guard let difficulty = Difficulty(rawValue: view.difficulty), let source = URL(string: view.source) else {
            preconditionFailure("unreadable repair guide \(view.key)")
        }
        self.init(id: view.key, title: view.title, signs: view.signs, difficulty: difficulty, time: view.time, tools: view.tools, parts: view.parts, steps: view.steps, cautions: view.cautions, source: source)
    }
}
