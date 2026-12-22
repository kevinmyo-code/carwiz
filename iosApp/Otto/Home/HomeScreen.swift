import OttoShared
import SwiftUI

struct HomeScreen: View {
    let garage: GarageShown
    let callLive: Bool
    let rateAsk: PastCallsShown.RateAsk?
    let onRate: (PastCallsShown.RateAsk, CallRating) -> Void
    let onBuildOfferClosed: (GarageShown.Car) -> Void
    let onCall: () -> Void
    let onPick: (GarageShown.Car) -> Void
    let onAnotherCar: () -> Void
    let onGo: (AppScreen) -> Void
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
        .dynamicTypeSize(...TextSizeLimit.home)
    }

    private var blocks: some View {
        VStack(spacing: OttoSpace.apart) {
            HomeCarBlocks(home: garage.home, onGo: onGo)
            if !callLive {
                if let rateAsk {
                    CallRatingBlock(question: rateAsk.question, onRate: { onRate(rateAsk, $0) })
                } else if case let .own(car) = garage.home, let offer = car.buildOffer {
                    BuildOfferBlock(offer: offer, onClose: { onBuildOfferClosed(car) })
                }
            }
            HomeCallBlock(callLive: callLive, about: about, onCall: onCall)
        }
        .padding(OttoSpace.edge)
    }

    private var topBar: some View {
        HStack(spacing: 0) {
            CarPicker(home: garage.home, open: menuOpen) { menuOpen.toggle() }
            Spacer(minLength: OttoSpace.near)
            AdapterLampKey(lamp: garage.lamp, connecting: garage.link?.connecting ?? false) { onGo(.adapter) }
            IconKey(icon: .garage, label: GarageWords.title) { onGo(.garage) }
            IconKey(icon: .settings, label: Words.settings) { onGo(.settings) }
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
                onAddCar: { close { onGo(.addCar(back: .home)) } }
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
