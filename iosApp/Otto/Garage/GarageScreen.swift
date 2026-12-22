import SwiftUI

struct GarageScreen: View {
    let shown: GarageShown
    let synced: Bool
    let notificationsOff: Bool
    let scanActions: ScanActions
    let onOpen: (GarageShown.Car) -> Void
    let onEditDetails: (GarageShown.Car) -> Void
    let onAnotherCar: () -> Void
    let onDelete: (GarageShown.Car) -> Void
    let onAdd: () -> Void
    let onDisconnect: () -> Void
    let onOpenAdapter: () -> Void
    let onShareLog: () -> Void
    let onBack: () -> Void
    @State private var deleting: GarageShown.Car?

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: onBack) {
                    Spacer(minLength: 0)
                    SolidButton(text: Words.addCar, wide: false, enabled: !shown.callLive, action: onAdd)
                }
                ScrollView {
                    VStack(alignment: .leading, spacing: OttoSpace.apart) {
                        VStack(alignment: .leading, spacing: OttoSpace.near) {
                            OttoText(GarageWords.title, .title)
                                .accessibilityAddTraits(.isHeader)
                            OttoText(Words.garageIntro, .body, color: OttoColors.muted)
                                .fixedSize(horizontal: false, vertical: true)
                            if shown.callLive {
                                OttoText(Words.garageLockedInCall, .small, color: OttoColors.muted)
                                    .fixedSize(horizontal: false, vertical: true)
                            }
                            if shown.cars.isEmpty {
                                OttoText(Words.garageEmpty, .body, color: OttoColors.muted)
                                    .fixedSize(horizontal: false, vertical: true)
                            }
                        }
                        .padding(.horizontal, OttoSpace.section - OttoSpace.edge)
                        .padding(.bottom, OttoSpace.near)
                        ForEach(shown.cars) { car in
                            GarageCarRow(car: car, onOpen: { onOpen(car) }, onEditDetails: { onEditDetails(car) }, onDelete: shown.callLive ? nil : { deleting = car })
                        }
                        AnotherCarRow(selected: anotherCarSelected, enabled: !shown.callLive, onPick: onAnotherCar)
                        if let link = shown.link {
                            LinkStatus(
                                link: link,
                                held: shown.held,
                                notificationsOff: notificationsOff,
                                onDisconnect: onDisconnect,
                                onOpenAppSettings: scanActions.onOpenAppSettings,
                                onOpenAdapter: onOpenAdapter
                            )
                        }
                        ScanPanel(scan: shown.scan, actions: scanActions)
                        TextButton(text: Words.shareDebugLog, action: onShareLog)
                    }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.top, OttoSpace.near)
                    .padding(.bottom, OttoSpace.section)
                }
            }
            if let car = deleting {
                ConfirmSheet(
                    title: Words.deleteCarTitle(car.name),
                    message: Words.deleteCarBody,
                    secondMessage: synced ? Words.deleteOnAllPhones : nil,
                    action: Words.delete,
                    onConfirm: {
                        deleting = nil
                        onDelete(car)
                    },
                    onDismiss: { deleting = nil }
                )
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    private var anotherCarSelected: Bool {
        if case .another = shown.home {
            return true
        }
        return false
    }
}
