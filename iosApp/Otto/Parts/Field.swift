import SwiftUI

struct Field: View {
    let label: String
    @Binding var text: String
    var placeholder: String = ""
    var capitals: TextInputAutocapitalization = .words
    var wrong: String?
    @FocusState private var focused: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            OttoText(label, .label, color: OttoColors.muted)
                .accessibilityHidden(true)
            TextField("", text: $text, prompt: Text(placeholder).foregroundStyle(OttoColors.muted))
                .textInputAutocapitalization(capitals)
                .autocorrectionDisabled()
                .focused($focused)
                .fieldBox(focused: focused, wrong: wrong != nil)
                .accessibilityLabel(label)
            if let wrong {
                OttoText(wrong, .small, color: OttoColors.fault)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
    }
}

extension View {
    func fieldBox(focused: Bool, wrong: Bool = false) -> some View {
        let shape = RoundedRectangle(cornerRadius: OttoRadius.field)
        return fieldInput()
            .background(OttoColors.sunk, in: shape)
            .overlay(shape.strokeBorder(wrong ? OttoColors.fault : focused ? OttoColors.ink : OttoColors.line, lineWidth: focused ? OttoStroke.ring : OttoStroke.control))
    }

    func fieldInput() -> some View {
        font(OttoType.lead.face)
            .foregroundStyle(OttoColors.ink)
            .tint(OttoColors.ink)
            .padding(.horizontal, OttoSpace.gutter)
            .frame(minHeight: OttoSize.field)
    }
}
