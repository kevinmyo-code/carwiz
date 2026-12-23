import SwiftUI

struct DetailFields: View {
    @Binding var car: HandCar
    let wrong: Set<String>

    var body: some View {
        Field(label: Words.detailMake, text: $car.make, help: Words.makeHelp)
        Field(label: Words.detailModel, text: $car.model, help: Words.modelHelp)
        Field(label: Words.detailYear, text: $car.year, keyboard: .numberPad, help: Words.yearHelp, wrong: wrong.contains("Year") ? Words.yearWrong : nil)
        Field(label: Words.detailEngine, text: $car.engine, keyboard: .decimalPad, unit: Words.engineUnit, help: Words.engineHelp, wrong: wrong.contains("Engine") ? Words.engineWrong : nil)
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            OttoText(Words.fuelType, .label, color: OttoColors.muted)
            if let fuel = car.fuel, !DetailFields.fuels.contains(fuel) {
                OttoText(AboutCarWords.fuel(fuel), .lead)
            }
            SegmentedChoice(parts: DetailFields.fuels, picked: car.fuel, word: AboutCarWords.fuel) { car.fuel = $0 }
        }
    }

    private static let fuels = ["Gasoline", "Diesel", "Hybrid", "Electric"]
}

struct OdometerField: View {
    @Binding var car: HandCar
    let distanceSymbol: String
    let wrong: Set<String>
    var help: String? = nil

    var body: some View {
        Field(label: Words.detailOdometer, text: $car.odometer, keyboard: .numberPad, unit: distanceSymbol, help: help, wrong: wrong.contains("Odometer") ? Words.odometerWrong : nil)
    }
}
