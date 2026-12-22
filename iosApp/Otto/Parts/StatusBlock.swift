import SwiftUI

struct StatusBlock: View {
    enum Tone {
        case alert
        case plain
    }

    struct Stat: Identifiable {
        let label: String
        let value: String

        var id: String { label }
    }

    let tone: Tone
    let icon: OttoIcon?
    let word: String
    let line: String?
    var stats: [Stat] = []
    var foot: AnyView?

    var body: some View {
        VStack(alignment: .leading, spacing: StatusBlock.statsGap) {
            StatusFace(word: word) {
                VStack(alignment: .leading, spacing: 0) {
                    if let icon {
                        StatusIcon(icon: icon)
                            .padding(.bottom, StatusBlock.iconGap)
                    }
                    OttoText(word, .state, color: tone.ink)
                        .fixedSize(horizontal: false, vertical: true)
                        .accessibilityAddTraits(.isHeader)
                    if let line {
                        OttoText(line, .body, color: tone.ink)
                            .fixedSize(horizontal: false, vertical: true)
                            .padding(.top, OttoSpace.tight)
                    }
                    if !stats.isEmpty {
                        StatRow(stats: stats, ink: tone.ink)
                            .padding(.top, StatusBlock.statsGap)
                    }
                }
                .foregroundStyle(tone.ink)
                .accessibilityElement(children: .combine)
            }
            foot
        }
        .foregroundStyle(tone.ink)
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.vertical, OttoSpace.block)
        .padding(.horizontal, StatusBlock.sides)
        .background { StatusFill(tone: tone) }
    }

    static let sides: CGFloat = 22
    private static let iconGap: CGFloat = 10
    private static let statsGap: CGFloat = 18
}

extension StatusBlock.Tone {
    var fill: Color {
        switch self {
        case .alert: OttoColors.alert
        case .plain: OttoColors.card
        }
    }

    var ink: Color {
        switch self {
        case .alert: OttoColors.onAlert
        case .plain: OttoColors.ink
        }
    }
}

struct StatRow: View {
    let stats: [StatusBlock.Stat]
    let ink: Color

    var body: some View {
        ViewThatFits(in: .horizontal) {
            HStack(alignment: .top, spacing: StatRow.gap) {
                ForEach(Array(stats.enumerated()), id: \.element.id) { index, stat in
                    StatView(stat: stat, ruled: index > 0, ink: ink)
                }
            }
            VStack(alignment: .leading, spacing: OttoSpace.near) {
                ForEach(stats) { stat in
                    StatView(stat: stat, ruled: false, ink: ink)
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private static let gap: CGFloat = 24
}

private struct StatView: View {
    let stat: StatusBlock.Stat
    let ruled: Bool
    let ink: Color

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.lines) {
            OttoText(stat.label, .small, color: ink)
            OttoText(stat.value, .subtitle, color: ink)
        }
        .fixedSize()
        .padding(.leading, ruled ? OttoStroke.control + StatView.ruleGap : 0)
        .overlay(alignment: .leading) {
            if ruled {
                Rectangle().fill(ink).frame(width: OttoStroke.control)
            }
        }
        .accessibilityElement(children: .combine)
    }

    private static let ruleGap: CGFloat = 14
}
