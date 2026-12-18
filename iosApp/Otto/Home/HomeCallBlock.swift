import SwiftUI

struct HomeCallBlock: View {
    let callLive: Bool
    let about: String?
    let onCall: () -> Void

    var body: some View {
        Button(action: onCall) {
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                OttoText(CallWords.call(live: callLive), .hero, color: OttoColors.onCall)
                    .fixedSize(horizontal: false, vertical: true)
                if let about {
                    OttoText(about, .body, color: OttoColors.onCall)
                        .lineLimit(1)
                        .truncationMode(.tail)
                }
            }
            .padding(OttoSize.callBlockPadding)
            .frame(maxWidth: .infinity, minHeight: OttoSize.callBlock, maxHeight: .infinity, alignment: .bottomLeading)
            .background(alignment: .topTrailing) {
                Punched(icon: .dial, size: OttoSize.dialMark)
                    .foregroundStyle(OttoColors.onCall)
                    .offset(x: HomeCallBlock.pastRight, y: -HomeCallBlock.pastTop)
            }
            .background(OttoColors.call)
            .clipShape(RoundedRectangle(cornerRadius: OttoRadius.block))
            .contentShape(RoundedRectangle(cornerRadius: OttoRadius.block))
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
    }

    private static let pastRight: CGFloat = 44
    private static let pastTop: CGFloat = 52
}
