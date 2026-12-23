import SwiftUI

struct CallPill: View {
    let callLive: Bool
    let about: String?
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: OttoSize.callPillGap) {
                Punched(icon: .dial, size: OttoSize.callPillIcon)
                    .callSpot(.pillDial)
                VStack(alignment: .leading, spacing: 0) {
                    OttoText(CallWords.call(live: callLive), .subtitle, color: OttoColors.onCall)
                        .oneLine()
                    if !callLive, let about {
                        OttoText(about, .small, color: OttoColors.onCall)
                            .lineLimit(1)
                            .truncationMode(.tail)
                    }
                }
                Spacer(minLength: 0)
            }
            .foregroundStyle(OttoColors.onCall)
            .padding(.horizontal, OttoSize.callPillPadding)
            .frame(maxWidth: .infinity, minHeight: OttoSize.callPill)
            .background(OttoColors.call, in: Capsule())
            .contentShape(Capsule())
            .callSpot(.pill)
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
        .padding(.horizontal, OttoSpace.edge)
        .padding(.top, OttoSpace.near)
        .padding(.bottom, OttoSize.callPillFoot)
    }
}
