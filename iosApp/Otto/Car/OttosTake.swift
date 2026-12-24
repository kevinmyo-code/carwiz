import OttoShared
import SwiftUI

enum OttosTake {
    enum Step {
        case cameBack(codes: String, fix: String?)
        case fixFirst(codes: String, first: String, then: String?)
        case service(DueService)
        case unexplained(codes: String, count: Int)
        case confirm(codes: String, fix: String?)
        case openIssue(String)
    }

    struct Row {
        let step: Step
        let ask: CallAsk
    }

    case needsScan
    case allClear
    case stillChecking
    case steps([Row])
}

extension OttosTake {
    init(view: TakeView) {
        if let steps = view as? TakeStepsView {
            self = .steps(steps.steps.map { Row(step: OttosTake.step($0), ask: $0.ask) })
        } else if view is TakeAllClearView {
            self = .allClear
        } else if view is TakeStillCheckingView {
            self = .stillChecking
        } else {
            guard view is TakeNeedsScanView else {
                preconditionFailure("no case for \(view)")
            }
            self = .needsScan
        }
    }

    private static func step(_ view: TakeStepView) -> Step {
        if let cameBack = view as? TakeCameBackView {
            return .cameBack(codes: cameBack.codes, fix: cameBack.fix)
        }
        if let fixFirst = view as? TakeFixFirstView {
            return .fixFirst(codes: fixFirst.codes, first: fixFirst.first, then: fixFirst.then)
        }
        if let service = view as? TakeServiceView {
            return .service(DueService(view: service.due))
        }
        if let unexplained = view as? TakeUnexplainedView {
            return .unexplained(codes: unexplained.codes, count: Int(unexplained.count))
        }
        if let confirm = view as? TakeConfirmView {
            return .confirm(codes: confirm.codes, fix: confirm.fix)
        }
        guard let issue = view as? TakeOpenIssueView else {
            preconditionFailure("no case for \(view)")
        }
        return .openIssue(issue.text)
    }
}

struct OttosTakeSection: View {
    let take: OttosTake
    let onAsk: ((CallAsk) -> Void)?

    var body: some View {
        Block(head: TakeWords.head, note: note, spacing: 0, tone: .otto) {
            switch take {
            case .needsScan:
                quiet(TakeWords.needsScan)
            case .allClear:
                quiet(TakeWords.allClear)
            case .stillChecking:
                quiet(TakeWords.stillChecking)
            case let .steps(rows):
                ForEach(Array(rows.enumerated()), id: \.offset) { index, row in
                    StepRow(row: row, ruled: index > 0, onAsk: onAsk)
                }
            }
        }
    }

    private var note: String? {
        guard case .steps = take, onAsk != nil else { return nil }
        return TakeWords.tapToCall
    }

    private func quiet(_ text: String) -> some View {
        OttoText(text, .small, color: OttoColors.onCall)
            .fixedSize(horizontal: false, vertical: true)
            .padding(.vertical, OttoSpace.tight)
    }
}

private struct StepRow: View {
    let row: OttosTake.Row
    let ruled: Bool
    let onAsk: ((CallAsk) -> Void)?

    var body: some View {
        VStack(spacing: 0) {
            if ruled {
                RowRule(color: OttoColors.callKey)
            }
            HStack(spacing: OttoSpace.row) {
                OttoText(TakeWords.line(row.step), .body, color: OttoColors.onCall)
                    .fixedSize(horizontal: false, vertical: true)
                    .frame(maxWidth: .infinity, alignment: .leading)
                if let onAsk {
                    AskKey { onAsk(row.ask) }
                }
            }
            .padding(.vertical, OttoSpace.near)
            .frame(minHeight: OttoSize.listRow)
        }
    }
}

private struct AskKey: View {
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Punched(icon: .dial, size: OttoSize.cardDotIcon)
                .foregroundStyle(OttoColors.onCall)
                .frame(width: OttoSize.cardDot, height: OttoSize.cardDot)
                .background(OttoColors.callKey, in: Circle())
                .frame(width: OttoSize.touch, height: OttoSize.touch)
                .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(TakeWords.callAbout)
    }
}

enum TakeWords {
    static let head = Words.ottosTake
    static let needsScan = Words.takeNeedsScan
    static let allClear = Words.takeAllClear
    static let stillChecking = Words.takeStillChecking
    static let callAbout = Words.takeCallAbout
    static let tapToCall = Words.takeTapToCall

    static func line(_ step: OttosTake.Step) -> String {
        switch step {
        case let .cameBack(codes, fix):
            return fix.map { Words.takeCameBack(codes, $0) } ?? Words.takeCameBackUnnamed(codes)
        case let .fixFirst(codes, first, then):
            guard let then else {
                return Words.takeFixOnly(codes, first)
            }
            return Words.takeFixFirst(codes, first, then)
        case let .service(due):
            return Words.takeService(CarLogWords.dueItem(due.item), CarLogWords.dueLine(due))
        case let .unexplained(codes, count):
            return Words.takeUnexplained(count, codes)
        case let .confirm(codes, fix):
            return fix.map { Words.takeConfirm(codes, $0) } ?? Words.takeConfirmUnnamed(codes)
        case let .openIssue(text):
            return Words.takeOpenIssue(text)
        }
    }
}
