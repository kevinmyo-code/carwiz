import SwiftUI

struct CallBar: View {
    let word: String
    var time: String? = nil
    var startedAt: Date? = nil
    let onReturn: () -> Void
    @Environment(\.dynamicTypeSize) private var textSize

    var body: some View {
        Button(action: onReturn) {
            HStack(spacing: OttoSpace.row) {
                Lamp(color: OttoColors.onCall)
                if textSize > .large {
                    VStack(alignment: .leading, spacing: 0) {
                        wayBack
                        stateAndTime
                    }
                } else {
                    wayBack
                    stateAndTime
                        .layoutPriority(1)
                }
            }
            .padding(.horizontal, OttoSize.callBarSides)
            .frame(minHeight: OttoSize.callBar)
            .background(OttoColors.call, in: Capsule())
            .contentShape(Capsule())
            .callSpot(.bar)
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits([.isButton, .updatesFrequently])
        .padding(.horizontal, OttoSpace.row)
        .padding(.vertical, OttoSpace.tight)
    }

    private var wayBack: some View {
        OttoText(Words.callBar, .strong, color: OttoColors.onCall)
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var stateAndTime: some View {
        CallClock(fixed: time, startedAt: startedAt) { clock in
            OttoText([word, clock].compactMap { $0 }.joined(separator: " "), .small, color: OttoColors.onCall)
                .lineLimit(1)
        }
    }
}
