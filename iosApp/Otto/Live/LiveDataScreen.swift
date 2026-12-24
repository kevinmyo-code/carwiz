import SwiftUI

struct LiveDataScreen: View {
    let shown: LiveShown
    let paused: Bool
    let onFocus: (LiveShown.Value) -> Void
    let onPause: () -> Void
    let onBack: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            TopBar(onBack: onBack) {
                Spacer(minLength: 0)
            }
            ScreenTitle(LiveWords.title, line: LiveWords.line(shown.status, paused: paused), lamp: lamp)
            ScrollViewReader { page in
                ScrollView {
                    VStack(spacing: OttoSpace.apart) {
                        if let focus = shown.focus {
                            FocusBlock(value: focus, windowMinutes: shown.windowMinutes)
                        }
                        ForEach(rows, id: \.first?.id) { row in
                            HStack(spacing: OttoSpace.apart) {
                                ForEach(row) { value in
                                    ValueTile(value: value, windowMinutes: shown.windowMinutes) {
                                        onFocus(value)
                                        withAnimation { page.scrollTo(LiveDataScreen.top, anchor: .top) }
                                    }
                                }
                            }
                        }
                    }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.bottom, OttoSpace.section)
                    .id(LiveDataScreen.top)
                }
            }
            if shown.focus != nil {
                SolidButton(text: paused ? LiveWords.resume : LiveWords.pause, action: onPause)
                    .environment(\.footButtons, true)
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.top, OttoSpace.near)
                    .padding(.bottom, OttoSize.callPillFoot)
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    private var rows: [[LiveShown.Value]] {
        stride(from: 0, to: shown.others.count, by: LiveDataScreen.tilesInARow).map {
            Array(shown.others[$0..<min($0 + LiveDataScreen.tilesInARow, shown.others.count)])
        }
    }

    private var lamp: Color? {
        switch shown.status {
        case .reading: paused ? OttoColors.muted : OttoColors.ink
        case .starting: OttoColors.muted
        case .noAdapter, .carSilent, .nothingSupported: nil
        }
    }

    private static let tilesInARow = 2
    private static let top = "top"
}

private struct FocusBlock: View {
    let value: LiveShown.Value
    let windowMinutes: Int

    var body: some View {
        Block(head: value.name, spacing: 0) {
            NewestReading(value: value, figure: .figure, unit: .subtitle)
            LiveTrace(trace: value.trace, height: OttoSize.liveChart, stroke: OttoStroke.trace, windowMinutes: windowMinutes, grid: true)
                .id(value.id)
                .padding(.top, FocusBlock.chartAbove)
                .padding(.bottom, FocusBlock.chartBelow)
            HStack {
                OttoText(LiveWords.windowStart(windowMinutes), .small, color: OttoColors.muted)
                Spacer(minLength: OttoSpace.near)
                OttoText(LiveWords.now, .small, color: OttoColors.muted)
            }
            if let stats = value.stats {
                StatRow(
                    stats: [
                        StatusBlock.Stat(label: LiveWords.low, value: stats.low),
                        StatusBlock.Stat(label: LiveWords.high, value: stats.high),
                        StatusBlock.Stat(label: LiveWords.average, value: stats.average),
                    ],
                    ink: OttoColors.ink
                )
                .padding(.top, FocusBlock.statsAbove)
            }
        }
    }

    private static let chartAbove: CGFloat = 14
    private static let chartBelow: CGFloat = 6
    private static let statsAbove: CGFloat = 14
}

private struct ValueTile: View {
    let value: LiveShown.Value
    let windowMinutes: Int
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            TileFace {
                OttoText(value.name, .small, color: OttoColors.muted)
                    .lineLimit(1)
                    .truncationMode(.tail)
                NewestReading(value: value, figure: .subtitle, unit: .small)
                    .padding(.top, OttoSpace.lines)
                LiveTrace(trace: value.trace, height: OttoSize.sparkline, stroke: OttoStroke.sparkline, windowMinutes: windowMinutes)
                    .padding(.top, ValueTile.sparkAbove)
            }
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
    }

    private static let sparkAbove: CGFloat = 8
}

private struct NewestReading: View {
    let value: LiveShown.Value
    let figure: OttoType
    let unit: OttoType

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: NewestReading.unitGap) {
            if let newest = value.newest {
                OttoText(newest, figure)
                    .oneLine()
                    .layoutPriority(1)
                OttoText(value.unit, unit, color: OttoColors.muted)
                    .lineLimit(1)
                    .truncationMode(.tail)
            } else {
                OttoText(LiveWords.notRead, unit, color: OttoColors.muted)
            }
        }
    }

    private static let unitGap: CGFloat = 4
}
