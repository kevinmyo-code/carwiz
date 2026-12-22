import SwiftUI

struct Foot<Content: View>: View {
    @ViewBuilder let content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            content
        }
        .environment(\.footButtons, true)
        .padding(.horizontal, OttoSpace.edge)
        .padding(.top, OttoSpace.near)
        .padding(.bottom, OttoSize.callPillFoot)
    }
}
