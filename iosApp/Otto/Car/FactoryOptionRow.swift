import SwiftUI

struct FactoryOptionRow<Trailing: View>: View {
    let option: SheetOption
    @ViewBuilder let trailing: Trailing

    var body: some View {
        VStack(spacing: 0) {
            RowRule()
            HStack(spacing: OttoSpace.row) {
                HStack(spacing: OttoSpace.row) {
                    OttoText(option.name, .body)
                        .fixedSize(horizontal: false, vertical: true)
                        .frame(maxWidth: .infinity, alignment: .leading)
                    if let code = option.code {
                        OttoText(code, .heading)
                    }
                }
                .padding(.vertical, OttoSpace.near)
                .accessibilityElement(children: .combine)
                trailing
            }
            .frame(minHeight: OttoSize.touch)
        }
    }
}

extension FactoryOptionRow where Trailing == EmptyView {
    init(option: SheetOption) {
        self.init(option: option) { EmptyView() }
    }
}
