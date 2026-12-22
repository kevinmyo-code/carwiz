import CoreGraphics
import Foundation
import OttoShared

enum CodeFrame {
    case saved(Sheet)
    case noneForCode
    case notRead

    enum Condition: String {
        case idle = "Idle"
        case driving = "Driving"
        case unknown = "Unknown"
    }

    enum Verdict: String {
        case inRange = "InRange"
        case high = "High"
        case low = "Low"
    }

    struct Normal {
        let from: Double
        let to: Double
        let verdict: Verdict
    }

    struct Bar {
        let dot: Double
        let normal: Normal?

        var outside: Bool {
            normal.map { $0.verdict != .inRange } ?? false
        }
    }

    struct Row {
        let name: String
        let figure: String?
        let unit: String
        let bar: Bar?
    }

    struct Sheet {
        let read: Date
        let condition: Condition
        let rows: [Row]
    }

    struct Trend {
        let name: String
        let from: DateComponents
        let line: [CGPoint]
        let codeSet: Double?
    }
}

extension CodeFrame.Trend {
    init(view: FrameTrendView) {
        name = view.name
        from = DateComponents(year: Int(view.fromYear), month: Int(view.fromMonth), day: Int(view.fromDay))
        line = view.line.map { CGPoint(x: $0.x, y: $0.y) }
        codeSet = view.codeSet?.doubleValue
    }
}

extension CodeFrame {
    init(view: FrameLookupView) {
        if let saved = view as? FrameSavedView {
            self = .saved(CodeFrame.sheet(saved))
        } else if view is FrameNotReadView {
            self = .notRead
        } else {
            self = .noneForCode
        }
    }

    static func sheet(_ view: FrameSavedView) -> Sheet {
        Sheet(read: Date(timeIntervalSince1970: view.readSeconds), condition: condition(view.condition), rows: view.rows.map(row))
    }

    private static func row(_ view: FrameRowView) -> Row {
        Row(name: view.name, figure: view.figure, unit: view.unit, bar: view.bar.map { bar in
            Bar(dot: bar.dot, normal: bar.normal.map { Normal(from: $0.from, to: $0.to, verdict: verdict($0.verdict)) })
        })
    }

    private static func condition(_ name: String) -> Condition {
        guard let condition = Condition(rawValue: name) else {
            preconditionFailure("no frame condition named \(name)")
        }
        return condition
    }

    private static func verdict(_ name: String) -> Verdict {
        guard let verdict = Verdict(rawValue: name) else {
            preconditionFailure("no frame verdict named \(name)")
        }
        return verdict
    }
}
