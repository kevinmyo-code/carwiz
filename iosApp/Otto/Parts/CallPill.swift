import SwiftUI

struct CallPill: View {
    let title: String
    let line: String?
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: OttoSize.callPillGap) {
                Punched(icon: .dial, size: OttoSize.callPillIcon)
                    .callSpot(.pillDial)
                VStack(alignment: .leading, spacing: 0) {
                    OttoText(title, .subtitle, color: OttoColors.onCall)
                        .oneLine()
                    if let line {
                        OttoText(line, .small, color: OttoColors.onCall)
                            .lineLimit(2)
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

extension CallPill {
    init(callLive: Bool, about: String?, action: @escaping () -> Void) {
        self.init(title: CallWords.call(live: callLive), line: callLive ? nil : about, action: action)
    }
}
