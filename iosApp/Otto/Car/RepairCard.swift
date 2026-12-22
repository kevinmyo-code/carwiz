import OttoShared
import SwiftUI

struct RepairAsk {
    enum Question {
        case part(String)
        case fault(String)
        case unnamed
    }

    let question: Question
    let about: String
    let hasCodes: Bool
    let source: RepairTapView?
}

extension RepairAsk {
    init(view: RepairTapView) {
        self.init(question: RepairAsk.question(view), about: view.about, hasCodes: view.hasCodes, source: view)
    }

    private static func question(_ view: RepairTapView) -> Question {
        if view.work == RepairWork.newpart {
            return .part(view.repair)
        }
        if view.work == RepairWork.faultfixed {
            return .fault(view.repair)
        }
        guard view.work == RepairWork.unnamed else {
            preconditionFailure("no question for \(view.work)")
        }
        return .unnamed
    }
}

struct RepairCard: View {
    let ask: RepairAsk
    let onAnswer: (RepairWorked) -> Void

    var body: some View {
        Block(spacing: OttoSpace.row) {
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                OttoText(RepairCardWords.question(ask.question), .heading)
                    .fixedSize(horizontal: false, vertical: true)
                    .accessibilityAddTraits(.isHeader)
                OttoText(ask.about, .small, color: OttoColors.muted)
                    .fixedSize(horizontal: false, vertical: true)
            }
            ViewThatFits(in: .horizontal) {
                HStack(spacing: OttoSpace.near) { keys }
                VStack(alignment: .leading, spacing: OttoSpace.near) { keys }
            }
        }
    }

    @ViewBuilder private var keys: some View {
        TonalButton(text: Words.repairTapYes, wide: false) { onAnswer(RepairWorked.yes) }
        TonalButton(text: Words.repairTapNo, wide: false) { onAnswer(RepairWorked.no) }
        TonalButton(text: Words.repairTapNotSure, wide: false) { onAnswer(RepairWorked.notsure) }
    }
}

enum RepairCardWords {
    static func question(_ question: RepairAsk.Question) -> String {
        switch question {
        case let .part(repair):
            return Words.repairTapPart(repair)
        case let .fault(repair):
            return Words.repairTapFault(repair)
        case .unnamed:
            return Words.repairTapUnnamed
        }
    }

    static func thanks(for ask: RepairAsk, _ worked: RepairWorked) -> String {
        if worked == RepairWorked.yes {
            return ask.hasCodes ? Words.repairTappedCodeGone : Words.repairTappedGone
        }
        return worked == RepairWorked.no ? Words.repairTappedStillThere : Words.repairTappedNotSure
    }
}
