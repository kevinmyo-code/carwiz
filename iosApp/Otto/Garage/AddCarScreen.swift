import SwiftUI

struct AddCarScreen: View {
    let vinReadable: (String) -> Bool
    let onSave: (String, String) -> Void
    let onBack: () -> Void
    @State private var name = ""
    @State private var vin = ""

    var body: some View {
        let vinOk = vinReadable(vin)
        let nameOk = !name.trimmingCharacters(in: .whitespaces).isEmpty
        VStack(spacing: 0) {
            TopBar(title: "Add a car", onBack: onBack)
            ScrollView {
                VStack(alignment: .leading, spacing: OttoSpace.apart) {
                    Block {
                        Field(label: "Name", text: $name, placeholder: "Mum's Corolla")
                    }
                    Block(head: "VIN") {
                        OttoText("Plug in the adapter and scan, and Otto reads the VIN. Or type the 17 characters from the windscreen.", .small, color: OttoColors.muted)
                            .fixedSize(horizontal: false, vertical: true)
                        Field(
                            label: "VIN",
                            text: $vin,
                            capitals: .characters,
                            wrong: vinOk ? nil : "A VIN has 17 letters and digits, with no I, O or Q."
                        )
                    }
                    SolidButton(text: "Save to garage", enabled: nameOk && vinOk) {
                        onSave(name, vin)
                    }
                    .padding(.top, OttoSpace.near)
                }
                .padding(.horizontal, OttoSpace.edge)
                .padding(.top, OttoSpace.near)
                .padding(.bottom, OttoSpace.section)
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }
}
