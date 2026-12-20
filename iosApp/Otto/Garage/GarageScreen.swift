import SwiftUI

struct GarageScreen: View {
    let shown: GarageShown
    let scanActions: ScanActions
    let onOpen: (GarageShown.Car) -> Void
    let onAnotherCar: () -> Void
    let onDelete: (GarageShown.Car) -> Void
    let onAdd: () -> Void
    let onDisconnect: () -> Void
    let onOpenAdapter: () -> Void
    let onBack: () -> Void
    @State private var deleting: GarageShown.Car?

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: onBack) {
                    Spacer(minLength: 0)
                    SolidButton(text: "Add car", wide: false, enabled: !shown.callLive, action: onAdd)
                }
                ScrollView {
                    VStack(alignment: .leading, spacing: OttoSpace.apart) {
                        VStack(alignment: .leading, spacing: OttoSpace.near) {
                            OttoText(GarageWords.title, .title)
                                .accessibilityAddTraits(.isHeader)
                            OttoText("Pick the car you are working on. Otto talks about the selected car.", .body, color: OttoColors.muted)
                                .fixedSize(horizontal: false, vertical: true)
                            if shown.callLive {
                                OttoText("You can change the selected car after the call.", .small, color: OttoColors.muted)
                                    .fixedSize(horizontal: false, vertical: true)
                            }
                            if shown.cars.isEmpty {
                                OttoText("No cars yet. Add one, or plug in an adapter and scan. Otto reads the VIN.", .body, color: OttoColors.muted)
                                    .fixedSize(horizontal: false, vertical: true)
                            }
                        }
                        .padding(.horizontal, OttoSpace.section - OttoSpace.edge)
                        .padding(.bottom, OttoSpace.near)
                        ForEach(shown.cars) { car in
                            GarageCarRow(car: car, onOpen: { onOpen(car) }, onDelete: { deleting = car })
                        }
                        AnotherCarRow(selected: anotherCarSelected, enabled: !shown.callLive, onPick: onAnotherCar)
                        if let link = shown.link {
                            LinkStatus(link: link, held: shown.held, onDisconnect: onDisconnect, onOpenAdapter: onOpenAdapter)
                        }
                        ScanPanel(scan: shown.scan, actions: scanActions)
                    }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.top, OttoSpace.near)
                    .padding(.bottom, OttoSpace.section)
                }
            }
            if let car = deleting {
                ConfirmSheet(
                    title: "Delete \(car.name)?",
                    message: "Its scans, code history, maintenance log, and drives are deleted too.",
                    action: "Delete",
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
