import SwiftUI

struct CarPicker: View {
    let home: GarageShown.Home
    let open: Bool
    let onToggle: () -> Void

    var body: some View {
        Button(action: onToggle) {
            HStack(spacing: OttoSpace.near) {
                OttoText(name, .heading)
                    .lineLimit(1)
                    .truncationMode(.tail)
                Punched(icon: .down, size: OttoSize.pickerChevron)
                    .foregroundStyle(OttoColors.ink)
            }
            .padding(.leading, OttoSize.pickerLeading)
            .padding(.trailing, OttoSize.pickerTrailing)
            .frame(minHeight: OttoSize.picker)
            .background(OttoColors.card, in: Capsule())
            .contentShape(Capsule())
        }
        .buttonStyle(.plain)
        .accessibilityLabel("Car: \(name). Choose a car")
        .accessibilityValue(open ? "Open" : "")
    }

    private var name: String {
        switch home {
        case let .own(car):
            return car.name
        case .another:
            return GarageWords.anotherCar
        case .none:
            return GarageWords.title
        }
    }
}
