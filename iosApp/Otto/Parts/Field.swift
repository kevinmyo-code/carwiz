import SwiftUI

struct Field: View {
    let label: String
    @Binding var text: String
    var placeholder: String = ""
    var capitals: TextInputAutocapitalization = .words
    var keyboard: UIKeyboardType = .default
    var unit: String?
    var help: String?
    var wrong: String?
    var face: OttoType = .lead
    var axis: Axis = .horizontal
    @FocusState private var focused: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            OttoText(label, .label, color: OttoColors.muted)
                .accessibilityHidden(true)
            HStack(spacing: OttoSpace.near) {
                TextField("", text: $text, prompt: Text(placeholder).foregroundStyle(OttoColors.muted), axis: axis)
                    .textInputAutocapitalization(capitals)
                    .keyboardType(keyboard)
                    .autocorrectionDisabled()
                    .focused($focused)
                    .font(face.face)
                    .accessibilityLabel(label)
                if let unit {
                    OttoText(unit, .heading, color: OttoColors.muted)
                        .fixedSize()
                        .accessibilityHidden(true)
                }
            }
            .fieldBox(focused: focused, wrong: wrong != nil)
            if let line = wrong ?? help {
                OttoText(line, .small, color: wrong == nil ? OttoColors.muted : OttoColors.fault)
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
