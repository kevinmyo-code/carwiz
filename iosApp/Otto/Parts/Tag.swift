import SwiftUI

struct Tag: View {
    let text: String

    var body: some View {
        OttoText(text, .label)
            .padding(.horizontal, OttoSize.tagPadding)
            .frame(minHeight: OttoSize.tag)
            .overlay(RoundedRectangle(cornerRadius: OttoRadius.control).strokeBorder(OttoColors.line, lineWidth: OttoStroke.control))
    }
}
