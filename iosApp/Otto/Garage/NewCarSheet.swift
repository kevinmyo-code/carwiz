import SwiftUI

struct NewCarSheet: View {
    let offer: GarageShown.NewCar
    let onClaim: (GarageShown.CouldBe) -> Void
    let onAdd: (String) -> Void
    let onJustCheck: (() -> Void)?
    let onDismiss: () -> Void
    @State private var name = ""

    var body: some View {
        Sheet(title: offer.clashesWith == nil ? Words.newCarTitle : Words.newCarTitleClash, onDismiss: onDismiss) {
            OttoText(words, .lead)
                .fixedSize(horizontal: false, vertical: true)
            ForEach(offer.couldBe) { car in
                if car.main {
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
            if offer.addIsMain {
                SolidButton(text: offer.mayBeSaved ? Words.newCarAddNew : Words.add) { onAdd(name) }
            } else {
                TonalButton(text: Words.newCarAddNew) { onAdd(name) }
            }
        }
    }

    private var words: String {
        guard let vin = offer.vin else {
            return offer.couldBe.isEmpty ? Words.newCarBodyNoVin : Words.newCarPickNoVin
        }
        if let mistyped = offer.couldBe.first(where: { $0.mistyped }) {
            return Words.newCarMistyped(vin, mistyped.name)
        }
        guard let readAs = offer.readAs else {
            return offer.mayBeSaved ? Words.newCarPick(vin) : Words.newCarBody(vin)
        }
        if let clashesWith = offer.clashesWith {
            return Words.newCarClash(readAs, clashesWith)
        }
        return offer.mayBeSaved ? Words.newCarReadPick(readAs) : Words.newCarRead(readAs)
    }
}
