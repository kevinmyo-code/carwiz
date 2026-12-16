import SwiftUI

struct LinkLine: View {
    let text: String

    var body: some View {
        HStack(spacing: OttoSpace.near) {
            Lamp()
            OttoText(text, .small, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
        }
    }
}
