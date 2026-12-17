import SwiftUI

struct CarPicker: View {
    let garage: GarageShown
    let locked: Bool
    let onPick: (GarageShown.Car) -> Void
    let onAnotherCar: () -> Void
    let onGarage: () -> Void

    var body: some View {
        Menu {
            Picker("Car", selection: picked) {
                ForEach(garage.cars) { car in
                    Text(car.name).tag(Pick.car(car.id))
                }
                Text("Another car").tag(Pick.another)
            }
            .pickerStyle(.inline)
            .disabled(locked)
            Divider()
            Button("My garage", action: onGarage)
        } label: {
            HStack(spacing: OttoSpace.near) {
                OttoText(name, .strong)
                    .lineLimit(1)
                    .truncationMode(.tail)
                Punched(icon: .down, size: OttoSize.chevron)
                    .foregroundStyle(OttoColors.ink)
            }
            .padding(.leading, OttoSpace.gutter)
            .padding(.trailing, OttoSpace.row)
            .frame(minHeight: OttoSize.switcher)
            .overlay(RoundedRectangle(cornerRadius: OttoRadius.control).strokeBorder(OttoColors.line, lineWidth: OttoStroke.control))
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel("Car: \(name). Choose a car")
    }

    private enum Pick: Hashable {
        case car(String)
        case another
        case none
    }

    private var picked: Binding<Pick> {
        Binding(
            get: {
                switch garage.home {
                case let .own(car):
                    return Pick.car(car.id)
                case .another:
                    return Pick.another
                case .none:
                    return Pick.none
                }
            },
            set: { pick in
                switch pick {
                case let .car(id):
                    if let car = garage.cars.first(where: { $0.id == id }) {
                        onPick(car)
                    }
                case .another:
                    onAnotherCar()
                case .none:
                    break
                }
            }
        )
    }

    private var name: String {
        switch garage.home {
        case let .own(car):
            return car.name
        case .another:
            return "Another car"
        case .none:
            return "My garage"
        }
    }
}
