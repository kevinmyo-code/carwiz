import SwiftUI

struct Tag: View {
    let text: String
    var fault = false

    var body: some View {
        OttoText(text, .label, color: fault ? OttoColors.fault : OttoColors.ink)
            .padding(.horizontal, OttoSize.tagPadding)
            .frame(minHeight: OttoSize.tag)
            .overlay(RoundedRectangle(cornerRadius: OttoRadius.control).strokeBorder(fault ? OttoColors.fault : OttoColors.line, lineWidth: OttoStroke.control))
    }
}
