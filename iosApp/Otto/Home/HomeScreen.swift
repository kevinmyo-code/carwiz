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

    var body: some View {
        VStack(spacing: 0) {
            HStack(spacing: 0) {
                CarPicker(garage: garage, locked: callLive, onPick: onPick, onAnotherCar: onAnotherCar, onGarage: onGarage)
                Spacer(minLength: OttoSpace.near)
                IconKey(icon: dark ? .sun : .moon, label: dark ? "Light mode" : "Dark mode", action: onToggleDark)
                IconKey(icon: .settings, label: "Settings", action: onSettings)
            }
            .padding(.leading, OttoSpace.gutter)
            .padding(.trailing, OttoSpace.gutter - OttoSize.backInset)
            .frame(minHeight: OttoSize.topBar)
            GeometryReader { space in
                ScrollView {
                    VStack(spacing: OttoSpace.homeKey) {
                        HomeCallKey(callLive: callLive, onCall: onCall)
                        HomeCarCard(home: garage.home, onOpen: openHomeCar)
                    }
                    .padding(.horizontal, OttoSpace.gutter)
                    .padding(.top, OttoSpace.gutter)
                    .padding(.bottom, OttoSize.topBar)
                    .frame(maxWidth: .infinity, minHeight: space.size.height)
                }
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    private func openHomeCar() {
        if case let .own(car) = garage.home {
            onOpenCar(car)
        } else {
            onGarage()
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

private struct HomeCallKey: View {
    let callLive: Bool
    let onCall: () -> Void

    var body: some View {
        Button(action: onCall) {
            VStack(spacing: OttoSpace.row) {
                KeyDisc(icon: .dial, look: .call, size: OttoSize.homeKey, iconSize: OttoSize.homeKeyIcon)
                OttoText(words, .title)
            }
        }
        .buttonStyle(.plain)
        .accessibilityLabel(words)
    }

    private var words: String {
        callLive ? "Return to call" : "Call Otto"
    }
}

private struct HomeCarCard: View {
    let home: GarageShown.Home
    let onOpen: () -> Void

    var body: some View {
        Button(action: onOpen) {
            HStack(spacing: OttoSpace.row) {
                if case let .own(car) = home {
                    healthIcon(car.health)
                }
                VStack(alignment: .leading, spacing: OttoSpace.lines) {
                    lines
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                Punched(icon: .next)
                    .foregroundStyle(OttoColors.muted)
            }
            .padding(OttoSpace.gutter)
            .frame(maxWidth: .infinity, minHeight: OttoSize.listRow)
            .background(OttoColors.card)
            .overlay(Rectangle().strokeBorder(OttoColors.line, lineWidth: OttoStroke.control))
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityHint(hint)
    }

    @ViewBuilder
    private func healthIcon(_ health: GarageShown.Health) -> some View {
        switch health {
        case .trouble:
            Punched(icon: .engine).foregroundStyle(OttoColors.fault)
        case .clear:
            Punched(icon: .check).foregroundStyle(OttoColors.ink)
        default:
            Color.clear.frame(width: OttoSize.icon, height: OttoSize.icon)
        }
    }

    @ViewBuilder
    private var lines: some View {
        switch home {
        case let .own(car):
            OttoText(car.name, .heading)
            OttoText(GarageWords.health(car.health).uppercased(), .code, color: troubled(car) ? OttoColors.fault : OttoColors.ink)
            if let line = GarageWords.scanLine(car.health) {
                OttoText(line, .small, color: OttoColors.muted)
            }
        case .another:
            OttoText("Another car", .heading)
            OttoText("Not in your garage. Otto saves nothing about it.", .small, color: OttoColors.muted)
        case .none:
            OttoText("No car yet", .heading)
            OttoText("Add one in the garage, or plug in an adapter and scan.", .small, color: OttoColors.muted)
        }
    }

    private var hint: String {
        if case .own = home {
            return "Opens the car"
        }
        return "Opens the garage"
    }

    private func troubled(_ car: GarageShown.Car) -> Bool {
        if case .trouble = car.health {
            return true
        }
        return false
    }
}
