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
            FormTopBar(title: Words.addCarBar, line: Words.addCarByHand, onBack: onBack)
            ScrollView {
                VStack(alignment: .leading, spacing: OttoSpace.apart) {
                    FormHeadline(text: Words.addCarTitle)
                    Block(head: Words.addCarNeeds, note: Words.addCarLeaveEmpty, spacing: OttoSpace.gutter) {
                        Field(label: Words.vinOptional, text: $car.vin, capitals: .characters, keyboard: .asciiCapable, help: Words.vinHelp, wrong: wrongVin(wrong))
                        DetailFields(car: $car, wrong: wrong)
                        OdometerField(car: $car, distanceSymbol: distanceSymbol, wrong: wrong)
                    }
                    Block {
                        Field(label: Words.carNameOptional, text: named, help: Words.carNameHelp)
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
