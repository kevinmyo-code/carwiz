import SwiftUI

struct CarNames: View {
    let cars: [GarageShown.Car]
    let home: GarageShown.Home
    let notMine: String?
    let onGo: (AppScreen) -> Void
    let onAddCar: (() -> Void)?
    @Environment(\.moves) private var moves

    private enum Place: Hashable {
        case car(String)
        case notMine
    }

    var body: some View {
        ScrollViewReader { scroller in
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: OttoSpace.near) {
                    ForEach(cars) { car in
                        CarName(name: car.name, picked: picked == .car(car.id)) { onGo(.car(car.id)) }
                            .id(Place.car(car.id))
                    }
                    if let notMine {
                        CarName(name: notMine, picked: picked == .notMine) { onGo(.home) }
                            .id(Place.notMine)
                    }
                    addCar
                }
            }
            .onAppear {
                if let picked {
                    scroller.scrollTo(picked)
                }
            }
            .onChange(of: picked) { _, picked in
                guard let picked else { return }
                withAnimation(moves ? .default : nil) { scroller.scrollTo(picked) }
            }
        }
        .accessibilityElement(children: .contain)
        .accessibilityLabel(Words.yourCars)
    }

    private var addCar: some View {
        Button(action: { onAddCar?() }) {
            Punched(icon: .plus)
                .foregroundStyle(onAddCar == nil ? OttoColors.muted : OttoColors.ink)
                .frame(width: OttoSize.touch, height: OttoSize.touch)
        }
        .disabled(onAddCar == nil)
        .accessibilityLabel(Words.addCarTitle)
    }

    private var picked: Place? {
        switch home {
        case let .own(car): .car(car.id)
        case .another: .notMine
        case .none: nil
        }
    }
}

private struct CarName: View {
    let name: String
    let picked: Bool
    let onPick: () -> Void

    var body: some View {
        Button(action: onPick) {
            OttoText(name, .heading, color: picked ? OttoColors.onInk : OttoColors.ink)
                .lineLimit(1)
                .padding(.horizontal, OttoSize.carNameSides)
                .frame(minHeight: OttoSize.carName)
                .background(picked ? OttoColors.ink : OttoColors.card, in: Capsule())
                .contentShape(Capsule())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(picked ? .isSelected : [])
    }
}
