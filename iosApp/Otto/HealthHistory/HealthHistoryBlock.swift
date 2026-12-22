import SwiftUI

struct HealthHistoryBlock: View {
    let shown: HealthHistoryShown
    let onOpen: () -> Void

    var body: some View {
        Button(action: onOpen) {
            Block(spacing: OttoSpace.row) {
                HStack(spacing: OttoSpace.near) {
                    OttoText(Words.healthHistory, .label, color: OttoColors.muted)
                    Spacer(minLength: 0)
                    Punched(icon: .next, size: OttoSize.chevron)
                        .foregroundStyle(OttoColors.muted)
                }
                OttoText(HealthHistoryWords.headline(shown), .subtitle)
                    .fixedSize(horizontal: false, vertical: true)
                ForEach(shown.carLanes) { lane in
                    CodeLaneRow(lane: lane, window: shown.window, showsMeaning: false)
                }
                if !shown.carLanes.isEmpty {
                    TickRow(ticks: shown.ticks)
                }
                if shown.lanesLeftOut > 0 {
                    OttoText(Words.healthMore(shown.lanesLeftOut), .small, color: OttoColors.muted)
                }
            }
            .multilineTextAlignment(.leading)
            .contentShape(RoundedRectangle(cornerRadius: OttoRadius.block))
        }
        .buttonStyle(.plain)
    }
}
