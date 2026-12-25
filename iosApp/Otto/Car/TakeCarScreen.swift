import SwiftUI

struct TakeActions {
    let onAdd: (() -> Void)?
    let onTryAgain: () -> Void
    let onClose: () -> Void
}

struct TakeCarScreen: View {
    let taking: Taking
    let distanceSymbol: String
    let actions: TakeActions

    var body: some View {
        VStack(spacing: 0) {
            TopBar(onBack: actions.onClose) {
                Spacer(minLength: 0)
            }
            ScreenTitle(Words.takeTitle)
            ScrollView {
                VStack(alignment: .leading, spacing: OttoSpace.apart) {
                    shown
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, OttoSpace.edge)
                .padding(.bottom, OttoSpace.section)
            }
            Foot {
                buttons
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    @ViewBuilder private var shown: some View {
        switch taking {
        case let .offered(car, _, _):
            OfferedCar(car: car, distanceSymbol: distanceSymbol)
        case let .ended(why):
            Block {
                OttoText(why.head, .heading)
                    .fixedSize(horizontal: false, vertical: true)
                Plain(text: why.line)
            }
        case .opening:
            Muted(text: Words.takeOpening)
                .padding(.horizontal, OttoSpace.row)
        case .added:
            Muted(text: Words.takeAdded)
                .padding(.horizontal, OttoSpace.row)
        }
    }

    @ViewBuilder private var buttons: some View {
        switch taking {
        case let .offered(car, adding, failed):
            if failed {
                Plain(text: Words.giveNoAnswer)
            }
            if actions.onAdd == nil {
                Plain(text: Words.takeAfterCall)
            }
            SolidButton(text: adding ? Words.takeAdding : add(car), enabled: actions.onAdd != nil && !adding) { actions.onAdd?() }
            TonalButton(text: Words.takeNotNow, enabled: !adding, action: actions.onClose)
        case let .ended(why):
            if why == .noAnswer {
                SolidButton(text: Words.takeTryAgain, action: actions.onTryAgain)
            }
            TonalButton(text: Words.takeClose, action: actions.onClose)
        case .opening, .added:
            TonalButton(text: Words.takeClose, action: actions.onClose)
        }
    }

    private func add(_ car: Taking.Car) -> String {
        car.joins == nil ? Words.takeAdd : Words.takeAddHistory
    }
}

private struct OfferedCar: View {
    let car: Taking.Car
    let distanceSymbol: String

    var body: some View {
        Muted(text: Words.takeIntro)
            .padding(.horizontal, OttoSpace.row)
        Block {
            OttoText(car.model, .heading)
                .fixedSize(horizontal: false, vertical: true)
            Plain(text: car.vin.map { Words.shareVin($0) } ?? Words.takeNoVin)
            if let odometer = car.odometer {
                Plain(text: ShareScanWords.mileage(odometer, symbol: distanceSymbol))
            }
            Plain(text: ShareHistoryWords.scans(car.scans))
            Plain(text: Words.takeEntries(car.entries))
            Muted(text: sent)
        }
        if let mine = car.joins {
            Plain(text: Words.takeJoins(mine))
                .padding(.horizontal, OttoSpace.row)
        }
        Muted(text: Words.takeCompare)
            .padding(.horizontal, OttoSpace.row)
    }

    private var sent: String {
        let day = CarLogWords.day(car.sent)
        return car.sellerAppConfirmed ? Words.takeReal(day) : Words.takeNotConfirmed(day)
    }
}

private extension Taking.End {
    var head: String {
        switch self {
        case .gone: Words.takeGone
        case .taken: Words.takeTaken
        case .own: Words.takeOwn
        case .noAnswer: Words.takeOffline
        case .unreadable: Words.takeUnreadable
        }
    }

    var line: String {
        switch self {
        case .gone: Words.takeGoneLine
        case .taken: Words.takeTakenLine
        case .own: Words.takeOwnLine
        case .noAnswer: Words.takeOfflineLine
        case .unreadable: Words.takeUnreadableLine
        }
    }
}
