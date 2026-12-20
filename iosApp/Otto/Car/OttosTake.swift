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

    case needsScan
    case allClear
    case steps([Step])
}

extension OttosTake {
    init(view: TakeView) {
        if let steps = view as? TakeStepsView {
            self = .steps(steps.steps.map(OttosTake.step))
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

    var body: some View {
        Block(head: TakeWords.head, spacing: 0) {
            switch take {
            case .needsScan:
                quiet(TakeWords.needsScan)
            case .allClear:
                quiet(TakeWords.allClear)
            case let .steps(steps):
                ForEach(Array(steps.enumerated()), id: \.offset) { index, step in
                    LogRow(ruled: index > 0) {
                        OttoText(TakeWords.line(step), .body)
                            .fixedSize(horizontal: false, vertical: true)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }
            }
        }
    }

    private func quiet(_ text: String) -> some View {
        OttoText(text, .small, color: OttoColors.muted)
            .fixedSize(horizontal: false, vertical: true)
            .padding(.vertical, OttoSpace.tight)
    }
}

enum TakeWords {
    static let head = "Otto's take"
    static let needsScan = "Scan the car so Otto can weigh in."
    static let allClear = "Nothing needs you right now."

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
