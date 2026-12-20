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
    case steps([Row])
}

extension OttosTake {
    init(view: TakeView) {
        if let steps = view as? TakeStepsView {
            self = .steps(steps.steps.map { Row(step: OttosTake.step($0), ask: $0.ask) })
        } else if view is TakeAllClearView {
            self = .allClear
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
        Block(head: TakeWords.head, note: note, spacing: 0) {
            switch take {
            case .needsScan:
                quiet(TakeWords.needsScan)
            case .allClear:
                quiet(TakeWords.allClear)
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
        OttoText(text, .small, color: OttoColors.muted)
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
                RowRule()
            }
            HStack(spacing: OttoSpace.row) {
                OttoText(TakeWords.line(row.step), .body)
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
                .foregroundStyle(OttoColors.ink)
                .frame(width: OttoSize.cardDot, height: OttoSize.cardDot)
                .background(OttoColors.sunk, in: Circle())
                .frame(width: OttoSize.touch, height: OttoSize.touch)
                .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(TakeWords.callAbout)
    }
}

enum TakeWords {
    static let head = "Otto's take"
    static let needsScan = "Scan the car so Otto can weigh in."
    static let allClear = "Nothing needs you right now."
    static let callAbout = "Call Otto about this"
    static let tapToCall = "Tap to call Otto about it"

    static func line(_ step: OttosTake.Step) -> String {
        switch step {
        case let .cameBack(codes, fix):
            return "\(codes) came back after the \(fixed(fix)). Call Otto about what's next."
        case let .fixFirst(codes, first, then):
            guard let then else {
                return "For \(codes), check the \(first)."
            }
            return "For \(codes), check the \(first) first, then the \(then)."
        case let .service(due):
            return "\(CarLogWords.dueItem(due.item)). \(CarLogWords.dueLine(due))."
        case let .unexplained(codes, count):
            return "\(codes) \(count == 1 ? "is" : "are") on. Call Otto to find the cause."
        case let .confirm(codes, fix):
            return "Scan in about two weeks to check the \(fixed(fix)) cleared \(codes)."
        case let .openIssue(text):
            return "Still open: \(text)"
        }
    }

    private static func fixed(_ fix: String?) -> String {
        fix.map { "\($0) fix" } ?? "fix"
    }
}
