import SwiftUI

struct AddCarScreen: View {
    let distanceSymbol: String
    let wrongFields: (HandCar) -> Set<String>
    let scan: GarageShown.Scan
    let scanActions: ScanActions
    let onAdd: (HandCar) -> Void
    let onNotMine: (() -> Void)?
    let onBack: () -> Void
    @State private var car = HandCar()

    var body: some View {
        let wrong = wrongFields(car)
        VStack(spacing: 0) {
            FormTopBar(title: Words.addCarBar, line: Words.addCarByHand, onBack: onBack)
            ScrollView {
                VStack(alignment: .leading, spacing: OttoSpace.apart) {
                    FormHeadline(text: Words.addCarTitle)
                    ScanPanel(scan: scan, actions: scanActions)
                    Block(head: Words.addCarNeeds, note: Words.addCarLeaveEmpty, spacing: OttoSpace.gutter) {
                        VinField(label: Words.vinOptional, text: $car.vin, wrong: wrongVin(wrong))
                        DetailFields(car: $car, wrong: wrong)
                        OdometerField(car: $car, distanceSymbol: distanceSymbol, wrong: wrong)
                    }
                    Block {
                        Field(label: Words.carNameOptional, text: named, help: Words.carNameHelp)
                    }
                    if let onNotMine {
                        Block(spacing: 0) {
                            OpenPageRow(name: GarageWords.anotherCar, line: GarageWords.anotherCarLine, action: onNotMine)
                        }
                    }
                }
                .padding(.horizontal, OttoSpace.edge)
                .padding(.top, OttoSpace.near)
                .padding(.bottom, OttoSpace.section)
            }
            Foot {
                SolidButton(text: Words.addCar, enabled: wrong.isEmpty) { onAdd(car) }
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    private var named: Binding<String> {
        Binding(get: { car.name }, set: { car.name = String($0.prefix(AddCarScreen.nameMost)) })
    }

    private func wrongVin(_ wrong: Set<String>) -> String? {
        if wrong.contains("Vin") {
            return Words.vinInvalid
        }
        return wrong.contains("VinInGarage") ? Words.vinInGarage : nil
    }

    private static let nameMost = 24
}
