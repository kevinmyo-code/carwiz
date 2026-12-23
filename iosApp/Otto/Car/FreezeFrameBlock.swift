import SwiftUI

struct FreezeFrameBlock: View {
    let frame: CodeFrame

    var body: some View {
        switch frame {
        case let .saved(sheet):
            MomentBlock(sheet: sheet)
        case .noneForCode:
            noFrame(Words.freezeFrameNone)
        case .notRead:
            noFrame(Words.freezeFrameNotRead)
        }
    }

    private func noFrame(_ text: String) -> some View {
        Block(head: Words.codeWhenSet) {
            Plain(text: text)
        }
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
