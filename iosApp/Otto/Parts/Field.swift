import SwiftUI

struct Field: View {
    let label: String
    @Binding var text: String
    var placeholder: String = ""
    var capitals: TextInputAutocapitalization = .words
    var wrong: String?

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            OttoText(label, .label, color: OttoColors.muted)
                .accessibilityHidden(true)
            TextField("", text: $text, prompt: Text(placeholder).foregroundStyle(OttoColors.muted))
                .font(OttoType.lead.face)
                .foregroundStyle(OttoColors.ink)
                .tint(OttoColors.ink)
                .textInputAutocapitalization(capitals)
                .autocorrectionDisabled()
                .padding(.horizontal, OttoSpace.gutter)
                .frame(minHeight: OttoSize.field)
                .overlay(RoundedRectangle(cornerRadius: OttoRadius.control).strokeBorder(wrong == nil ? OttoColors.line : OttoColors.fault, lineWidth: OttoStroke.control))
                .accessibilityLabel(label)
            if let wrong {
                OttoText(wrong, .small, color: OttoColors.fault)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
    }
}
