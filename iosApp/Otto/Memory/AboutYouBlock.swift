import SwiftUI

enum AboutYou {
    case name
    case answer(MemoryShown.Slot)
}

struct AboutYouBlock: View {
    let name: String?
    let answers: [MemoryShown.Answer]
    let learned: [MemoryShown.Row]
    let onOpen: (AboutYou) -> Void
    let onForget: (MemoryShown.Row) -> Void

    var body: some View {
        Block(head: Words.memoryAboutYou, spacing: 0) {
            OpenPageRow(name: Words.aboutYouName, line: name ?? Words.aboutYouNotSet) { onOpen(.name) }
            ForEach(answers, id: \.slot) { answer in
                OpenPageRow(name: answer.slot.words, line: answer.text ?? Words.aboutYouNotSet, ruled: true) { onOpen(.answer(answer.slot)) }
            }
            ForEach(learned) { row in
                MemoryRow(row: row, ruled: true, onForget: { onForget(row) })
            }
        }
    }
}

extension MemoryShown.Slot {
    var words: String {
        switch self {
        case .handsOn: Words.memoryProfileHandsOn
        case .tools: Words.memoryProfileTools
        case .answerStyle: Words.memoryProfileAnswers
        case .fixPreference: Words.memoryProfileRepairs
        case .repairBudget: Words.memoryProfileBudget
        case .preferredShop: Words.memoryProfileShop
        }
    }
}
