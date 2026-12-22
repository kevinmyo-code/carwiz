import SwiftUI

struct EditDetailsScreen: View {
    let car: GarageShown.Car
    let distanceSymbol: String
    let wrongFields: (_ start: HandCar, _ details: HandCar) -> Set<String>
    let onSave: (_ start: HandCar, _ details: HandCar) -> Void
    let onBack: () -> Void
    @State private var start: HandCar
    @State private var details: HandCar

    init(
        car: GarageShown.Car,
        start: HandCar,
        distanceSymbol: String,
        wrongFields: @escaping (_ start: HandCar, _ details: HandCar) -> Set<String>,
        onSave: @escaping (_ start: HandCar, _ details: HandCar) -> Void,
        onBack: @escaping () -> Void
    ) {
        self.car = car
        self.distanceSymbol = distanceSymbol
        self.wrongFields = wrongFields
        self.onSave = onSave
        self.onBack = onBack
        _start = State(initialValue: start)
        _details = State(initialValue: start)
    }

    var body: some View {
        let wrong = wrongFields(start, details)
        VStack(spacing: 0) {
            FormTopBar(title: Words.detailsTitle, line: car.name, onBack: onBack)
            ScrollView {
                VStack(alignment: .leading, spacing: OttoSpace.apart) {
                    FormHeadline(text: car.missing.isEmpty ? Words.detailsAllKnown : Words.detailsMissing(car.missing.count))
                    Block(head: car.missing.isEmpty ? Words.detailsTold : Words.addCarNeeds, note: Words.addCarLeaveEmpty, spacing: OttoSpace.gutter) {
                        DetailFields(car: $details, wrong: wrong)
                        if asksOdometer {
                            OdometerField(car: $details, distanceSymbol: distanceSymbol, wrong: wrong, help: car.about.reportsNoOdometer ? Words.odometerNotReported : nil)
                        }
                    }
                }
                .padding(.horizontal, OttoSpace.edge)
                .padding(.top, OttoSpace.near)
                .padding(.bottom, OttoSpace.section)
            }
            Foot {
                SolidButton(text: Words.save, enabled: wrong.isEmpty) { onSave(start, details) }
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    private var asksOdometer: Bool {
        car.about.odometer == nil || car.missing.contains("odometer") || car.missing.contains("stale_odometer")
    }
}
