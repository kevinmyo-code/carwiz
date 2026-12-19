import SwiftUI

struct FreezeFrameScreen: View {
    let code: CarCodes.Row
    let trend: CodeFrame.Trend?
    let onBack: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            TopBar(onBack: onBack) {
                Spacer(minLength: 0)
            }
            ScreenTitle("Freeze frame", line: "What the car saw when the code set")
            ScrollView {
                VStack(alignment: .leading, spacing: OttoSpace.apart) {
                    CodeHero(code: code)
                    switch code.frame {
                    case let .saved(sheet):
                        MomentBlock(sheet: sheet)
                    case .noneForCode:
                        NoFrame(text: "The car saved no freeze frame for this code.")
                    case .notRead:
                        NoFrame(text: "No scan has read a freeze frame for this code yet.")
                    }
                    if let trend {
                        FrameTrendBlock(trend: trend)
                    }
                }
                .padding(.horizontal, OttoSpace.edge)
                .padding(.bottom, OttoSpace.section)
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }
}

enum FreezeFrameWords {
    static func read(_ sheet: CodeFrame.Sheet) -> String {
        let day = sheet.read.formatted(date: .abbreviated, time: .shortened)
        switch sheet.condition {
        case .idle: return "Idling when the code set. Read by the scan on \(day)."
        case .driving: return "Driving when the code set. Read by the scan on \(day)."
        case .unknown: return "Read by the scan on \(day)."
        }
    }

    static func normal(_ condition: CodeFrame.Condition) -> String {
        switch condition {
        case .idle: "The shaded part is normal for an idling engine"
        case .driving: "The shaded part is normal while driving"
        case .unknown: "The shaded part is normal whether idling or driving"
        }
    }

    static func trendHead(_ trend: CodeFrame.Trend) -> String {
        "\(trend.name), over 3 weeks"
    }

    static let today = "Today"

    static func verdict(_ verdict: CodeFrame.Verdict) -> String? {
        switch verdict {
        case .high: return "High"
        case .low: return "Low"
        case .inRange: return nil
        }
    }
}

private struct CodeHero: View {
    let code: CarCodes.Row

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.tight) {
            HStack {
                OttoText(code.code, OttoType.code.sized(40, line: 44), color: ink)
                Spacer(minLength: OttoSpace.near)
                HStack(spacing: OttoSpace.tight) {
                    ForEach(code.kinds, id: \.self) { kind in
                        Chip(text: CodesWords.tag(kind), tone: CodesWords.tone(kind) == .alert ? .onAlert : CodesWords.tone(kind))
                    }
                }
            }
            OttoText(code.meaning ?? CodesWords.unknownMeaning, .strong, color: ink)
                .fixedSize(horizontal: false, vertical: true)
            if case let .saved(sheet) = code.frame {
                OttoText(FreezeFrameWords.read(sheet), .body, color: ink)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(OttoSpace.block)
        .background(loud ? OttoColors.alert : OttoColors.card, in: RoundedRectangle(cornerRadius: OttoRadius.block))
        .accessibilityElement(children: .combine)
    }

    private var loud: Bool {
        code.kinds.contains { CodesWords.tone($0) == .alert }
    }

    private var ink: Color {
        loud ? OttoColors.onAlert : OttoColors.ink
    }
}

private struct MomentBlock: View {
    let sheet: CodeFrame.Sheet

    var body: some View {
        Block(head: "At that moment", spacing: 0) {
            if sheet.rows.contains(where: { $0.bar?.normal != nil }) {
                OttoText(FreezeFrameWords.normal(sheet.condition), .small, color: OttoColors.muted)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.bottom, OttoSpace.tight)
            }
            ForEach(Array(sheet.rows.enumerated()), id: \.offset) { index, row in
                if index > 0 {
                    RowRule()
                }
                FrameValueRow(row: row)
            }
        }
    }
}

private struct FrameValueRow: View {
    let row: CodeFrame.Row

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            HStack(alignment: .center, spacing: OttoSpace.near) {
                OttoText(row.name, .heading)
                    .fixedSize(horizontal: false, vertical: true)
                if let word = verdict {
                    OttoText(word, .label, color: OttoColors.fault)
                }
                Spacer(minLength: OttoSpace.near)
                if let figure = row.figure {
                    HStack(alignment: .lastTextBaseline, spacing: OttoSpace.tight) {
                        OttoText(figure, .subtitle, color: verdict == nil ? OttoColors.ink : OttoColors.fault)
                        OttoText(row.unit, .small, color: OttoColors.muted)
                    }
                } else {
                    OttoText("Not read", .label, color: OttoColors.muted)
                }
            }
            if let bar = row.bar {
                NormalBar(bar: bar)
            }
        }
        .padding(.vertical, OttoSpace.row)
        .accessibilityElement(children: .combine)
    }

    private var verdict: String? {
        row.bar?.normal.flatMap { FreezeFrameWords.verdict($0.verdict) }
    }
}

private struct NoFrame: View {
    let text: String

    var body: some View {
        Block {
            OttoText(text, .body)
                .fixedSize(horizontal: false, vertical: true)
        }
    }
}
