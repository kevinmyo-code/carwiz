import SwiftUI

struct BuildOfferBlock: View {
    let offer: BuildOffer
    let onClose: () -> Void

    var body: some View {
        HStack(alignment: .top, spacing: OttoSpace.near) {
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                OttoText(BuildWords.offerTitle(offer), .heading)
                    .fixedSize(horizontal: false, vertical: true)
                if let line = BuildWords.offerLine(offer) {
                    OttoText(line, .body, color: OttoColors.muted)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            .padding(.top, OttoSpace.near)
            .frame(maxWidth: .infinity, alignment: .leading)
            IconKey(icon: .close, label: Words.close, action: onClose)
        }
        .padding([.leading, .bottom], OttoSpace.block)
        .padding([.top, .trailing], OttoSpace.near)
        .background(OttoColors.card, in: RoundedRectangle(cornerRadius: OttoRadius.block))
        .environment(\.ottoSurface, .card)
    }
}
