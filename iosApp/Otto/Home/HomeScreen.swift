import SwiftUI

struct HomeScreen: View {
    let garage: GarageShown
    let callLive: Bool
    let lastCall: String?
    let onCall: () -> Void
    let onGarage: () -> Void
    let onOpenCar: (GarageShown.Car) -> Void
    let onSettings: () -> Void
    let onPastCalls: () -> Void

    var body: some View {
        ScrollView {
            VStack(spacing: 0) {
                HStack(spacing: 0) {
                    CarSwitcher(name: switcherName, onClick: onGarage)
                    Spacer(minLength: OttoSpace.row)
                    Button(action: onSettings) {
                        Punched(icon: .settings)
                            .foregroundStyle(OttoColors.ink)
                            .frame(width: OttoSize.touch, height: OttoSize.touch)
                    }
                    .accessibilityLabel("Settings")
                }
                .padding(.horizontal, OttoSpace.gutter)
                .frame(minHeight: OttoSize.topBar)
                VStack(spacing: 0) {
                    Wordmark()
                        .padding(.bottom, OttoSpace.near)
                    OttoText("Your mechanic", .label, color: OttoColors.muted)
                    if let link = garage.link {
                        LinkLine(text: GarageWords.link(link))
                            .padding(.top, OttoSpace.row)
                    }
                    Color.clear.frame(height: OttoSpace.homeKey)
                    HomeCallKey(callLive: callLive, onCall: onCall)
                }
                .frame(maxWidth: .infinity)
                .padding(.top, OttoSpace.section)
                .padding(.horizontal, OttoSpace.gutter)
                Color.clear.frame(height: OttoSpace.section)
                HomeCarRow(home: garage.home, onOpen: openHomeCar)
                PastCallsRow(last: lastCall, onOpen: onPastCalls)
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

    private var switcherName: String {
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

private struct CarSwitcher: View {
    let name: String
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            OttoText(name, .strong)
                .lineLimit(1)
                .truncationMode(.tail)
                .padding(.leading, OttoSpace.gutter)
                .padding(.trailing, OttoSpace.row)
                .frame(minHeight: OttoSize.switcher)
                .overlay(RoundedRectangle(cornerRadius: OttoRadius.control).strokeBorder(OttoColors.line, lineWidth: OttoStroke.control))
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

private struct HomeCallKey: View {
    let callLive: Bool
    let onCall: () -> Void

    var body: some View {
        Button(action: onCall) {
            VStack(spacing: OttoSpace.near) {
                KeyDisc(icon: .dial, look: .call, size: OttoSize.homeKey, iconSize: OttoSize.homeKeyIcon)
                OttoText(words, .heading)
            }
        }
        .buttonStyle(.plain)
        .accessibilityLabel(words)
    }

    private var words: String {
        callLive ? "Return to call" : "Call Otto"
    }
}

private struct HomeCarRow: View {
    let home: GarageShown.Home
    let onOpen: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            Rectangle().fill(OttoColors.quiet).frame(height: OttoStroke.rule)
            Button(action: onOpen) {
                HStack(spacing: OttoSpace.row) {
                    if case let .own(car) = home, case .trouble = car.health {
                        Punched(icon: .engine)
                            .foregroundStyle(OttoColors.fault)
                    }
                    VStack(alignment: .leading, spacing: OttoSpace.lines) {
                        lines
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .frame(minHeight: OttoSize.listRow - 2 * OttoSpace.row)
                .padding(.vertical, OttoSpace.row)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
        }
        .padding(.horizontal, OttoSpace.gutter)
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

    private func troubled(_ car: GarageShown.Car) -> Bool {
        if case .trouble = car.health {
            return true
        }
        return false
    }
}

private struct PastCallsRow: View {
    let last: String?
    let onOpen: () -> Void

    var body: some View {
        ListRow(action: onOpen) {
            Punched(icon: .history)
                .foregroundStyle(OttoColors.ink)
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                OttoText("Past calls", .heading)
                if let last {
                    OttoText(last, .small, color: OttoColors.muted)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            Punched(icon: .next)
                .foregroundStyle(OttoColors.muted)
        }
    }
}
