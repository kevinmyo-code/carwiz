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
                    OttoText(Words.addCarBar, .heading)
                        .accessibilityAddTraits(.isHeader)
                    OttoText(Words.addCarByHand, .small, color: OttoColors.muted)
                }
                .padding(.leading, OttoSpace.tight)
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            ScrollView {
                VStack(alignment: .leading, spacing: OttoSpace.apart) {
                    OttoText(Words.addCarTitle, .state)
                        .accessibilityAddTraits(.isHeader)
                        .padding(.horizontal, OttoSpace.row)
                        .padding(.bottom, OttoSpace.near)
                    Block(head: Words.addCarNeeds, note: Words.addCarLeaveEmpty, spacing: OttoSpace.gutter) {
                        detailFields(wrong)
                    }
                    Block {
                        Field(label: Words.carNameOptional, text: named, help: Words.carNameHelp)
                    }
                }
                .padding(.horizontal, OttoSpace.edge)
                .padding(.top, OttoSpace.near)
                .padding(.bottom, OttoSpace.section)
            }
            SolidButton(text: Words.addCar, enabled: wrong.isEmpty) { onAdd(car) }
                .environment(\.footButtons, true)
                .padding(.horizontal, OttoSpace.edge)
                .padding(.top, OttoSpace.near)
                .padding(.bottom, OttoSize.callPillFoot)
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    @ViewBuilder
    private func detailFields(_ wrong: Set<String>) -> some View {
        Field(label: Words.vinOptional, text: $car.vin, capitals: .characters, keyboard: .asciiCapable, help: Words.vinHelp, wrong: wrongLine("Vin", wrong) ?? wrongLine("VinInGarage", wrong))
        Field(label: Words.detailMake, text: $car.make, help: Words.makeHelp)
        Field(label: Words.detailModel, text: $car.model, help: Words.modelHelp)
        Field(label: Words.detailYear, text: $car.year, keyboard: .numberPad, help: Words.yearHelp, wrong: wrongLine("Year", wrong))
        Field(label: Words.detailEngine, text: $car.engine, keyboard: .decimalPad, unit: Words.engineUnit, help: Words.engineHelp, wrong: wrongLine("Engine", wrong))
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            OttoText(Words.fuelType, .label, color: OttoColors.muted)
            SegmentedChoice(parts: AddCarScreen.fuels, picked: car.fuel, word: AboutCarWords.fuel) { car.fuel = $0 }
        }
        Field(label: Words.detailOdometer, text: $car.odometer, keyboard: .numberPad, unit: distanceSymbol, wrong: wrongLine("Odometer", wrong))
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
        "Vin": Words.vinInvalid,
        "VinInGarage": Words.vinInGarage,
        "Year": Words.yearWrong,
        "Engine": Words.engineWrong,
        "Odometer": Words.odometerWrong,
    ]
}
