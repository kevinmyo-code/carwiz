import SwiftUI

struct HealthHistoryScreen: View {
    let car: String
    let shown: HealthHistoryShown
    let callLive: Bool
    let onCall: () -> Void
    let onShare: () -> Void
    let onBack: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            TopBar(onBack: onBack) {
                Spacer(minLength: 0)
                TonalButton(text: ShareHistoryWords.share, wide: false, action: onShare)
            }
            ScreenTitle(Words.healthHistory, line: HealthHistoryWords.windowLine(car, shown.window))
            ScrollView {
                VStack(alignment: .leading, spacing: OttoSpace.apart) {
                    HeadlineBlock(shown: shown)
                    ChartBlock(shown: shown)
                    if !shown.repairs.isEmpty {
                        RepairsBlock(repairs: shown.repairs, window: shown.window)
                    }
                    if !shown.earlier.isEmpty {
                        EarlierBlock(earlier: shown.earlier)
                    }
                }
                .padding(.horizontal, OttoSpace.edge)
                .padding(.bottom, OttoSpace.section)
            }
            CallPill(callLive: callLive, about: CallWords.about(car), action: onCall)
        }
        .background(OttoColors.page.ignoresSafeArea())
    }
}

private struct HeadlineBlock: View {
    let shown: HealthHistoryShown

    var body: some View {
        Block {
            OttoText(HealthHistoryWords.headline(shown), .state)
                .fixedSize(horizontal: false, vertical: true)
            OttoText(HealthHistoryWords.note(shown), .body, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
        }
    }
}

private struct ChartBlock: View {
    let shown: HealthHistoryShown

    var body: some View {
        Block(spacing: OttoSpace.gutter) {
            if !shown.engineLight.isEmpty {
                EngineLightRow(spans: shown.engineLight, onNow: shown.engineLightOnNow, window: shown.window)
            }
            ForEach(shown.lanes) { lane in
                CodeLaneRow(lane: lane, window: shown.window, showsMeaning: true)
            }
            ScansRow(scans: shown.scans)
            TickRow(ticks: shown.ticks)
            if !shown.marks.isEmpty {
                RowRule()
                MarkLegend(marks: shown.marks)
            }
        }
    }
}

private struct RepairsBlock: View {
    let repairs: [HealthHistoryShown.Repair]
    let window: HealthHistoryShown.Window

    var body: some View {
        Block(head: Words.healthRepairs, spacing: 0) {
            ForEach(Array(repairs.enumerated()), id: \.offset) { index, repair in
                LogRow(ruled: index > 0) {
                    RepairLines(repair: repair, window: window)
                }
            }
        }
    }
}

private struct RepairLines: View {
    let repair: HealthHistoryShown.Repair
    let window: HealthHistoryShown.Window

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.lines) {
            HStack(alignment: .firstTextBaseline, spacing: OttoSpace.row) {
                OttoText(HealthHistoryWords.repair(repair.work), .heading)
                    .fixedSize(horizontal: false, vertical: true)
                    .frame(maxWidth: .infinity, alignment: .leading)
                OttoText(HealthHistoryWords.shortDone(repair.done), .small, color: OttoColors.muted)
            }
            HStack(alignment: .top, spacing: OttoSpace.near) {
                if case .stayedAway = repair.verdict {
                    Punched(icon: .check, size: OttoSize.carHealthIcon)
                        .foregroundStyle(OttoColors.ink)
                        .padding(.top, OttoSpace.lines)
                }
                OttoText(HealthHistoryWords.verdict(repair.verdict, in: window), .body, color: color)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
    }

    private var color: Color {
        switch repair.verdict {
        case .cameBack, .cameBackLater: OttoColors.fault
        case .stayedAway, .driverSaysWorked, .driverSaysFailed, .tooSoon: OttoColors.ink
        }
    }
}

private struct EarlierBlock: View {
    let earlier: [HealthHistoryShown.EarlierCode]

    var body: some View {
        Block(head: Words.healthEarlier, spacing: 0) {
            ForEach(Array(earlier.enumerated()), id: \.element.id) { index, code in
                LogRow(ruled: index > 0) {
                    VStack(alignment: .leading, spacing: OttoSpace.tight) {
                        ViewThatFits(in: .horizontal) {
                            HStack(spacing: OttoSpace.near) {
                                OttoText(code.code, .code)
                                Spacer(minLength: 0)
                                lastSeen(code)
                            }
                            VStack(alignment: .leading, spacing: 0) {
                                OttoText(code.code, .code)
                                lastSeen(code)
                            }
                        }
                        OttoText(code.meaning, .body, color: OttoColors.muted)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
            }
        }
    }

    private func lastSeen(_ code: HealthHistoryShown.EarlierCode) -> some View {
        OttoText(Words.healthLastSeen(CarLogWords.day(code.lastSeen)), .small, color: OttoColors.muted)
    }
}
