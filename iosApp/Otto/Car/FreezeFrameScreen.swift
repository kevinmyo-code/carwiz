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
            ScreenTitle(Words.freezeFrameTitle, line: Words.freezeFrameLine)
            ScrollView {
                VStack(alignment: .leading, spacing: OttoSpace.apart) {
                    CodeHero(code: code)
                    switch code.frame {
                    case let .saved(sheet):
                        MomentBlock(sheet: sheet)
                    case .noneForCode:
                        NoFrame(text: Words.freezeFrameNone)
                    case .notRead:
                        NoFrame(text: Words.freezeFrameNotRead)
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
        case .idle: return Words.freezeFrameReadIdle(day)
        case .driving: return Words.freezeFrameReadDriving(day)
        case .unknown: return Words.freezeFrameReadUnknown(day)
        }
    }

    static func normal(_ condition: CodeFrame.Condition) -> String {
        switch condition {
        case .idle: Words.freezeFrameNormalIdle
        case .driving: Words.freezeFrameNormalDriving
        case .unknown: Words.freezeFrameNormalUnknown
        }
    }

    static func trendHead(_ trend: CodeFrame.Trend) -> String {
        Words.freezeFrameTrend(trend.name)
    }

    static let today = Words.freezeFrameToday

    static func verdict(_ verdict: CodeFrame.Verdict) -> String? {
        switch verdict {
        case .high: return Words.freezeFrameHigh
        case .low: return Words.freezeFrameLow
        case .inRange: return nil
        }
    }
}

private struct CodeHero: View {
    let code: CarCodes.Row

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.tight) {
            ViewThatFits(in: .horizontal) {
                HStack {
                    name
                    Spacer(minLength: OttoSpace.near)
                    kinds
                        .layoutPriority(1)
                }
                VStack(alignment: .leading, spacing: OttoSpace.tight) {
                    name
                    kinds
                }
            }
            OttoText(code.meaning, .strong, color: ink)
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

    private var name: some View {
        OttoText(code.code, OttoType.code.sized(40, line: 44, style: .largeTitle), color: ink)
    }

    private var kinds: some View {
        HStack(spacing: OttoSpace.tight) {
            ForEach(code.kinds, id: \.self) { kind in
                Chip(text: CodesWords.tag(kind), tone: CodesWords.tone(kind) == .alert ? .onAlert : CodesWords.tone(kind))
            }
        }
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
        Block(head: Words.freezeFrameMoment, spacing: 0) {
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
                    OttoText(Words.cardNotRead, .label, color: OttoColors.muted)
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
