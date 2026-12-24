import SwiftUI

struct NewCarSheet: View {
    let offer: GarageShown.NewCar
    let onClaim: (GarageShown.CouldBe) -> Void
    let onAdd: (String) -> Void
    let onJustCheck: (() -> Void)?
    let onDismiss: () -> Void
    @State private var name = ""

    var body: some View {
        let addIsMain = offer.couldBe.isEmpty
        Sheet(title: Words.newCarTitle, onDismiss: onDismiss) {
            OttoText(words(addIsMain), .lead)
                .fixedSize(horizontal: false, vertical: true)
            ForEach(offer.couldBe) { car in
                if offer.couldBe.count == 1 {
                    SolidButton(text: Words.newCarIsMine(car.name)) { onClaim(car) }
                } else {
                    TonalButton(text: Words.newCarIsMine(car.name)) { onClaim(car) }
                }
            }
            Field(label: Words.carNameOptional, text: $name, help: Words.carNameHelp)
            if let onJustCheck {
                TonalButton(text: Words.newCarJustCheck, action: onJustCheck)
                Muted(text: Words.newCarJustCheckHelp)
            }
        } buttons: {
            TonalButton(text: Words.notNow, action: onDismiss)
            if addIsMain {
                SolidButton(text: Words.add) { onAdd(name) }
            } else {
                TonalButton(text: Words.newCarAddNew) { onAdd(name) }
            }
        }
    }

    private func words(_ addOnly: Bool) -> String {
        if let vin = offer.vin, let mistyped = offer.couldBe.first(where: { $0.mistyped }) {
            return Words.newCarMistyped(vin, mistyped.name)
        }
        switch (addOnly, offer.vin) {
        case let (true, vin?):
            return Words.newCarBody(vin)
        case (true, nil):
            return Words.newCarBodyNoVin
        case let (false, vin?):
            return Words.newCarPick(vin)
        case (false, nil):
            return Words.newCarPickNoVin
        }
    }
}
