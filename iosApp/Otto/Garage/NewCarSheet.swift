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
        let named = !name.trimmingCharacters(in: .whitespaces).isEmpty
        Sheet(title: "New car found", onDismiss: onDismiss) {
            OttoText(words(addIsMain), .lead)
                .fixedSize(horizontal: false, vertical: true)
            ForEach(offer.couldBe) { car in
                if offer.couldBe.count == 1 {
                    MainButton(text: "This is my \(car.name)") { onClaim(car) }
                } else {
                    SecondButton(text: "This is my \(car.name)") { onClaim(car) }
                }
            }
            Field(label: "Name", text: $name)
            if let onJustCheck {
                SecondButton(text: "Not mine, just check it", action: onJustCheck)
            }
        } buttons: {
            SecondButton(text: "Not now", action: onDismiss)
            if addIsMain {
                MainButton(text: "Add", enabled: named) { onAdd(name) }
            } else {
                SecondButton(text: "Add a new car", enabled: named) { onAdd(name) }
            }
        }
    }

    private func words(_ addOnly: Bool) -> String {
        switch (addOnly, offer.vin) {
        case let (true, vin?):
            return "VIN \(vin) is not in your garage. Name it to add it with this scan."
        case (true, nil):
            return "The car did not give its VIN. Name it to add it with this scan."
        case let (false, vin?):
            return "VIN \(vin) is new to your garage. If it is a car you already have, pick it to give it this VIN and scan."
        case (false, nil):
            return "The car did not give its VIN. If it is a car you already have, pick it to give it this scan."
        }
    }
}
