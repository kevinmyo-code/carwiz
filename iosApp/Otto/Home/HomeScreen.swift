import OttoShared
import SwiftUI

struct HomeScreen: View {
    let garage: GarageShown
    let home: GarageShown.Home
    let check: CheckShown
    let checkActions: CarCheckActions
    let callLive: Bool
    let synced: Bool
    let rateAsk: PastCallsShown.RateAsk?
    let onRate: (PastCallsShown.RateAsk, CallRating) -> Void
    let onBuildOfferClosed: (GarageShown.Car) -> Void
    let carActions: (GarageShown.Car) -> CarActions
    let onCall: () -> Void
    let onGo: (AppScreen) -> Void
    let place: ScrollPlace
    var startsWith: CarSheet? = nil
    @State private var sheet: CarSheet?

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                HomeTopBar(garage: garage, home: home, notMine: notMine, callLive: callLive, onGo: onGo)
                page
                CallPill(callLive: callLive, about: about, action: onCall)
            }
            if let sheet, let ownCar {
                CarSheets(car: ownCar, open: sheet, synced: synced, actions: carActions(ownCar), onOpen: { self.sheet = $0 })
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
        .onAppear { sheet = startsWith }
        .onChange(of: ownCar?.id) { sheet = nil }
    }

    @ViewBuilder private var page: some View {
        if let ownCar {
            KeepsPlace(page: ownCar.id, place: place) {
                CarDashboard(car: ownCar, hotAt: garage.hot?.car == ownCar.id ? garage.hot?.coolant : nil, scan: garage.scan, callLive: callLive, actions: carActions(ownCar), onSheet: { sheet = $0 }, onGo: onGo) {
                    asks
                }
            }
            .id(ownCar.id)
        } else {
            KeepsPlace(page: HomeScreen.notOwnPage, place: place) {
                VStack(spacing: OttoSpace.apart) {
                    NotOwnCarBlocks(home: home, check: check, scan: garage.scan, checkActions: checkActions)
                    asks
                }
                .padding(.horizontal, OttoSpace.edge)
                .padding(.top, OttoSpace.tight)
                .padding(.bottom, OttoSpace.edge)
            }
            .scrollDismissesKeyboard(.interactively)
        }
    }

    @ViewBuilder private var asks: some View {
        if !callLive {
            if ownCar != nil, let otherCar = garage.otherCar {
                SwitchCarBlock(car: otherCar.name, onSwitch: { onGo(.car(otherCar.id)) })
            } else if let rateAsk {
                CallRatingBlock(question: rateAsk.question, onRate: { onRate(rateAsk, $0) })
            } else if let ownCar, let offer = ownCar.buildOffer {
                BuildOfferBlock(offer: offer, onClose: { onBuildOfferClosed(ownCar) })
            }
        }
    }

    private var ownCar: GarageShown.Car? {
        guard case let .own(car) = home else { return nil }
        return car
    }

    private var notMine: String? {
        guard case .another = garage.home else { return nil }
        return check.found?.shortName ?? GarageWords.anotherCar
    }

    private var about: String? {
        switch home {
        case let .own(car):
            return CallWords.about(car.name)
        case .another:
            return check.found?.name.map(CallWords.about) ?? CallWords.aboutAnother
        case .none:
            return nil
        }
    }

    private static let notOwnPage = "not own"
}

private struct HomeTopBar: View {
    let garage: GarageShown
    let home: GarageShown.Home
    let notMine: String?
    let callLive: Bool
    let onGo: (AppScreen) -> Void

    var body: some View {
        HStack(spacing: 0) {
            names
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.trailing, OttoSpace.near)
            AdapterLampKey(lamp: garage.lamp, connecting: garage.link?.connecting ?? false) { onGo(.adapter()) }
            IconKey(icon: .settings, label: Words.settings) { onGo(.settings) }
        }
        .padding(.leading, OttoSpace.edge)
        .padding(.trailing, OttoSize.backInset)
        .frame(minHeight: OttoSize.topBar)
    }

    @ViewBuilder private var names: some View {
        if let onlyCar {
            OttoText(onlyCar, .title)
                .lineLimit(1)
                .truncationMode(.tail)
                .accessibilityAddTraits(.isHeader)
                .padding(.leading, OttoSpace.near)
        } else {
            CarNames(cars: garage.cars, home: home, notMine: notMine, onGo: onGo, onAddCar: callLive ? nil : { onGo(.addCar) })
        }
    }

    private var onlyCar: String? {
        guard case let .own(car) = home, garage.cars.count == 1, notMine == nil else { return nil }
        return car.name
    }
}
