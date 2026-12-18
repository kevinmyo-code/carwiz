import SwiftUI

struct PastCallRow: View {
    let call: PastCallsShown.Call
    let ruled: Bool
    let onOpen: () -> Void

    var body: some View {
        ListRow(ruled: ruled, action: onOpen) {
            VStack(alignment: .leading, spacing: OttoSpace.tight) {
                OttoText(call.line, .label, color: OttoColors.muted)
                if let gist = call.gist {
                    OttoText(gist, .body)
                        .lineLimit(2)
                        .truncationMode(.tail)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            Punched(icon: .next, size: OttoSize.chevron)
                .foregroundStyle(OttoColors.muted)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("Open the call of \(call.line)")
        .accessibilityAddTraits(.isButton)
    }
}
