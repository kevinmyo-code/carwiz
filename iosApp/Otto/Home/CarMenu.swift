import SwiftUI

struct CarMenu: View {
    let garage: GarageShown
    let locked: Bool
    let onPick: (GarageShown.Car) -> Void
    let onAnotherCar: () -> Void
    let onAddCar: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            ForEach(garage.cars) { car in
                MenuRow(text: car.name, mark: picked(car) ? .picked : .unpicked, enabled: !locked) { onPick(car) }
            }
            MenuRow(text: GarageWords.anotherCar, mark: anotherPicked ? .picked : .unpicked, enabled: !locked, action: onAnotherCar)
            Rectangle()
                .fill(OttoColors.line)
                .frame(height: OttoStroke.rule)
                .padding(.horizontal, OttoSize.menuPadding)
                .padding(.vertical, OttoSpace.near)
                .accessibilityHidden(true)
            MenuRow(text: Words.addCarTitle, mark: .add, enabled: !locked, action: onAddCar)
        }
        .padding(.vertical, OttoSpace.near)
        .frame(minWidth: OttoSize.menuWidth, alignment: .leading)
        .fixedSize()
        .background(OttoColors.ink, in: RoundedRectangle(cornerRadius: OttoRadius.field))
        .accessibilityElement(children: .contain)
        .accessibilityAddTraits(.isModal)
    }

    private func picked(_ car: GarageShown.Car) -> Bool {
        if case let .own(home) = garage.home {
            return home.id == car.id
        }
        return false
    }

    private var anotherPicked: Bool {
        if case .another = garage.home {
            return true
        }
        return false
    }
}

private struct MenuRow: View {
    enum Mark {
        case picked
        case unpicked
        case add
    }

    let text: String
    let mark: Mark
    let enabled: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: OttoSpace.row) {
                OttoText(text, .heading, color: OttoColors.onInk)
                    .lineLimit(1)
                    .truncationMode(.tail)
                    .frame(maxWidth: MenuRow.longest, alignment: .leading)
                Spacer(minLength: 0)
                Punched(icon: mark == .add ? .plus : .check)
                    .foregroundStyle(OttoColors.onInk)
                    .opacity(mark == .unpicked ? 0 : 1)
            }
            .padding(.horizontal, OttoSize.menuPadding)
            .frame(maxWidth: .infinity, minHeight: OttoSize.menuRow, alignment: .leading)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .opacity(enabled ? 1 : MenuRow.offOpacity)
        .accessibilityAddTraits(mark == .picked ? .isSelected : [])
    }

    private static let longest: CGFloat = 260
    private static let offOpacity = 0.5
}
