import SwiftUI

struct AddCarScreen: View {
    let distanceSymbol: String
    let wrongFields: (HandCar) -> Set<String>
    let onAdd: (HandCar) -> Void
    let onBack: () -> Void
    @State private var car = HandCar()

    var body: some View {
        let wrong = wrongFields(car)
        VStack(spacing: 0) {
            TopBar(onBack: onBack) {
                VStack(alignment: .leading, spacing: 0) {
                    OttoText("New car", .heading)
                        .accessibilityAddTraits(.isHeader)
                    OttoText("Added by hand", .small, color: OttoColors.muted)
                }
                .padding(.leading, OttoSpace.tight)
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            ScrollView {
                VStack(alignment: .leading, spacing: OttoSpace.apart) {
                    OttoText("Add a car", .state)
                        .accessibilityAddTraits(.isHeader)
                        .padding(.horizontal, OttoSpace.row)
                        .padding(.bottom, OttoSpace.near)
                    Block(head: "Otto still needs", note: "Leave any empty", spacing: OttoSpace.gutter) {
                        detailFields(wrong)
                    }
                    Block {
                        Field(label: "Name, optional", text: named, help: "What you call the car. Otto uses it on calls.")
                    }
                }
                .padding(.horizontal, OttoSpace.edge)
                .padding(.top, OttoSpace.near)
                .padding(.bottom, OttoSpace.section)
            }
            SolidButton(text: "Add car", enabled: wrong.isEmpty) { onAdd(car) }
                .environment(\.footButtons, true)
                .padding(.horizontal, OttoSpace.edge)
                .padding(.top, OttoSpace.near)
                .padding(.bottom, OttoSize.callPillFoot)
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    @ViewBuilder
    private func detailFields(_ wrong: Set<String>) -> some View {
        Field(label: "VIN, optional", text: $car.vin, capitals: .characters, keyboard: .asciiCapable, help: "17 characters, on the door jamb or under the windscreen. Otto fills in what the VIN gives.", wrong: wrongLine("Vin", wrong))
        Field(label: "Make", text: $car.make, help: "Who built it. For example, Subaru.")
        Field(label: "Model", text: $car.model, help: "For example, Outback.")
        Field(label: "Year", text: $car.year, keyboard: .numberPad, help: "The model year.", wrong: wrongLine("Year", wrong))
        Field(label: "Engine", text: $car.engine, keyboard: .decimalPad, unit: "L", help: "For example, 2.5 L. It is on the engine cover or in the handbook.", wrong: wrongLine("Engine", wrong))
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            OttoText("Fuel type", .label, color: OttoColors.muted)
            SegmentedChoice(parts: AddCarScreen.fuels, picked: car.fuel, word: AboutCarWords.fuel) { car.fuel = $0 }
        }
        Field(label: "Odometer", text: $car.odometer, keyboard: .numberPad, unit: distanceSymbol, wrong: wrongLine("Odometer", wrong))
    }

    private var named: Binding<String> {
        Binding(get: { car.name }, set: { car.name = String($0.prefix(AddCarScreen.nameMost)) })
    }

    private func wrongLine(_ field: String, _ wrong: Set<String>) -> String? {
        wrong.contains(field) ? AddCarScreen.wrongLines[field] : nil
    }

    private static let nameMost = 24
    private static let fuels = ["Gasoline", "Diesel", "Hybrid", "Electric"]
    private static let wrongLines = [
        "Vin": "A VIN has 17 letters and digits, with no I, O or Q.",
        "Year": "Type the model year, such as 2016.",
        "Engine": "Type the size in litres, such as 2.5.",
        "Odometer": "Type the reading as a whole number.",
    ]
}
