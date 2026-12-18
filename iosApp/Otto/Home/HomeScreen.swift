import SwiftUI

struct HomeScreen: View {
    let garage: GarageShown
    let callLive: Bool
    let dark: Bool
    let onToggleDark: () -> Void
    let onCall: () -> Void
    let onPick: (GarageShown.Car) -> Void
    let onAnotherCar: () -> Void
    let onGarage: () -> Void
    let onOpenCar: (GarageShown.Car) -> Void
    let onSettings: () -> Void
    @State private var menuOpen = false

    var body: some View {
        ZStack(alignment: .topLeading) {
            VStack(spacing: 0) {
                topBar
                ViewThatFits(in: .vertical) {
                    blocks
                    ScrollView {
                        blocks
                    }
                }
            }
            if menuOpen {
                menu
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    private var blocks: some View {
        VStack(spacing: OttoSpace.apart) {
            HomeCarBlocks(home: garage.home, onOpenCar: onOpenCar, onGarage: onGarage)
            HomeCallBlock(callLive: callLive, about: about, onCall: onCall)
        }
        .padding(OttoSpace.edge)
    }

    private var topBar: some View {
        HStack(spacing: 0) {
            CarPicker(home: garage.home, open: menuOpen) { menuOpen.toggle() }
            Spacer(minLength: OttoSpace.near)
            IconKey(icon: dark ? .sun : .moon, label: dark ? "Light mode" : "Dark mode", action: onToggleDark)
            IconKey(icon: .settings, label: "Settings", action: onSettings)
        }
        .padding(.leading, OttoSpace.edge)
        .padding(.trailing, OttoSize.backInset)
        .frame(minHeight: OttoSize.topBar)
    }

    private var menu: some View {
        ZStack(alignment: .topLeading) {
            Color.clear
                .contentShape(Rectangle())
                .onTapGesture { menuOpen = false }
                .accessibilityLabel("Close menu")
                .accessibilityAddTraits(.isButton)
                .accessibilitySortPriority(-1)
            CarMenu(
                garage: garage,
                locked: callLive,
                onPick: { car in close { onPick(car) } },
                onAnotherCar: { close(onAnotherCar) },
                onGarage: { close(onGarage) }
            )
            .padding(.leading, OttoSpace.edge)
            .padding(.top, OttoSize.topBar)
        }
    }

    private func close(_ then: () -> Void) {
        menuOpen = false
        then()
    }

    private var about: String? {
        switch garage.home {
        case let .own(car):
            return CallWords.about(car.name)
        case .another:
            return CallWords.aboutAnother
        case .none:
            return nil
        }
    }
}

private struct IconKey: View {
    let icon: OttoIcon
    let label: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Punched(icon: icon)
                .foregroundStyle(OttoColors.ink)
                .frame(width: OttoSize.touch, height: OttoSize.touch)
        }
        .accessibilityLabel(label)
    }
}
