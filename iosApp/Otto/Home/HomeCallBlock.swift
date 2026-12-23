import SwiftUI

struct HomeCallBlock: View {
    let callLive: Bool
    let about: String?
    let onCall: () -> Void

    var body: some View {
        Button(action: onCall) {
            VStack(alignment: .leading, spacing: 0) {
                dialAboveWords
                words
                    .padding([.horizontal, .bottom], OttoSize.callBlockPadding)
            }
            .frame(maxWidth: .infinity, minHeight: OttoSize.callBlock, maxHeight: .infinity, alignment: .bottomLeading)
            .background(OttoColors.call)
            .clipShape(RoundedRectangle(cornerRadius: OttoRadius.block))
            .contentShape(RoundedRectangle(cornerRadius: OttoRadius.block))
            .callSpot(.block)
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
    }

    private var dialAboveWords: some View {
        GeometryReader { room in
            Punched(icon: .dial, size: OttoSize.dialMark)
                .foregroundStyle(OttoColors.onCall)
                .callSpot(.blockDial)
                .offset(
                    x: room.size.width - OttoSize.dialMark + HomeCallBlock.pastRight,
                    y: min(-HomeCallBlock.pastTop, room.size.height - OttoSpace.near - OttoSize.dialMark)
                )
        }
        .frame(minHeight: OttoSize.callBlockPadding)
    }

    private var words: some View {
        VStack(alignment: .leading, spacing: OttoSpace.lines) {
            OttoText(CallWords.call(live: callLive), .hero, color: OttoColors.onCall)
                .fixedSize(horizontal: false, vertical: true)
            if let about {
                OttoText(about, .body, color: OttoColors.onCall)
                    .lineLimit(1)
                    .truncationMode(.tail)
            }
        }
    }

    private static let pastRight: CGFloat = 44
    private static let pastTop: CGFloat = 52
}
