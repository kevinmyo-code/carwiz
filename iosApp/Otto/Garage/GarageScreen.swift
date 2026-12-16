import SwiftUI

struct GarageScreen: View {
    let shown: GarageShown
    let scanActions: ScanActions
    let onSelect: (GarageShown.Car) -> Void
    let onAnotherCar: () -> Void
    let onDelete: (GarageShown.Car) -> Void
    let onRename: (GarageShown.Car, String) -> Void
    let onAdd: () -> Void
    let onDisconnect: () -> Void
    let onBack: () -> Void
    @State private var deleting: GarageShown.Car?
    @State private var renaming: GarageShown.Car?

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: onBack) {
                    TopBarTitle(text: "My garage")
                    SecondButton(text: "Add car", wide: false, enabled: !shown.callLive, action: onAdd)
                }
                ScrollView {
                    VStack(alignment: .leading, spacing: 0) {
                        OttoText("Pick the car you are working on. Otto talks about the selected car.", .body, color: OttoColors.muted)
                            .fixedSize(horizontal: false, vertical: true)
                            .padding(.bottom, OttoSpace.gutter)
                        if shown.callLive {
                            OttoText("You can change the selected car after the call.", .small, color: OttoColors.muted)
                                .padding(.bottom, OttoSpace.gutter)
                        }
                        ForEach(shown.cars) { car in
                            GarageCarRow(car: car, onOpen: { onSelect(car) }, onDelete: { deleting = car })
                        }
                        if shown.cars.isEmpty {
                            EmptyGarage()
                        }
                        AnotherCarRow(selected: anotherCarSelected, enabled: !shown.callLive, onPick: onAnotherCar)
                        if case let .own(car) = shown.home {
                            CarDetailsSection(about: car.about, onRename: { renaming = car })
                                .padding(.top, OttoSpace.section)
                        }
                        if let link = shown.link {
                            LinkStatus(link: link, held: shown.held, onDisconnect: onDisconnect)
                                .padding(.top, OttoSpace.section)
                        }
                        ScanPanel(scan: shown.scan, actions: scanActions)
                            .padding(.top, OttoSpace.section)
                    }
                    .padding(.horizontal, OttoSpace.gutter)
                    .padding(.bottom, OttoSpace.section)
                }
            }
            if let car = renaming {
                RenameSheet(
                    current: car.name,
                    onRename: { name in
                        renaming = nil
                        onRename(car, name)
                    },
                    onDismiss: { renaming = nil }
                )
            }
            if let car = deleting {
                ConfirmSheet(
                    title: "Delete \(car.name)?",
                    message: "Its scans, code history, and maintenance log are deleted too.",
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

private struct EmptyGarage: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Rectangle().fill(OttoColors.ruleStrong).frame(height: OttoStroke.rule)
            OttoText("No cars yet. Add one, or plug in an adapter and scan. Otto reads the VIN.", .small, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
                .padding(.vertical, OttoSpace.row)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
