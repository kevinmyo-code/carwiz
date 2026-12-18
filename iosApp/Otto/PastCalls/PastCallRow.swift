import SwiftUI

struct PastCallRow: View {
    let call: PastCallsShown.Call
    let ruled: Bool
    let onOpen: () -> Void

    var body: some View {
        ListRow(ruled: ruled, action: onOpen) {
            VStack(alignment: .leading, spacing: OttoSpace.tight) {
                HStack(alignment: .firstTextBaseline, spacing: OttoSpace.near) {
                    OttoText(call.started, .heading)
                    Spacer(minLength: 0)
                    OttoText(call.carAndLength, .small, color: OttoColors.muted)
                        .multilineTextAlignment(.trailing)
                }
                if let gist = call.gist {
                    OttoText(gist, .body)
                        .lineLimit(2)
                        .truncationMode(.tail)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("Open the call of \(call.line)")
        .accessibilityAddTraits(.isButton)
    }
}
