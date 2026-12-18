import SwiftUI

struct CarScreen: View {
    let car: GarageShown.Car
    let scan: GarageShown.Scan
    let scanActions: ScanActions
    let callLive: Bool
    let onRename: (String) -> Void
    let onCall: () -> Void
    let onSwitch: () -> Void
    let onBack: () -> Void
    @State private var renaming = false

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: onBack) {
                    CarTitle(car: car)
                    TonalButton(text: "Switch", wide: false, action: onSwitch)
                        .padding(.leading, OttoSpace.near)
                }
                ScrollView {
                    VStack(alignment: .leading, spacing: OttoSpace.apart) {
                        VStack(alignment: .leading, spacing: OttoSpace.section) {
                            HealthBlock(health: car.health)
                            if let scan = car.lastScan {
                                CarGauges(scan: scan)
                            }
                        }
                        .padding(.horizontal, OttoSpace.section - OttoSpace.edge)
                        .padding(.bottom, OttoSpace.gutter)
                        CodesSection(codes: car.codes)
                        if !car.history.isEmpty {
                            HistorySection(history: car.history)
                        }
                        MaintenanceSection(log: car.maintenance)
                        if let scan = car.lastScan {
                            ReadingsSection(scan: scan)
                        }
                        CarDetailsSection(about: car.about, onRename: { renaming = true })
                        ScanPanel(scan: scan, actions: scanActions)
                    }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.top, OttoSpace.near)
                    .padding(.bottom, OttoSpace.section)
                }
                CallPill(callLive: callLive, about: CallWords.about(car.name), action: onCall)
            }
            if renaming {
                RenameSheet(
                    current: car.name,
                    onRename: { name in
                        renaming = false
                        onRename(name)
                    },
                    onDismiss: { renaming = false }
                )
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }
}

private struct CarTitle: View {
    let car: GarageShown.Car

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.lines) {
            OttoText(car.name, .title)
                .lineLimit(1)
                .truncationMode(.tail)
                .accessibilityAddTraits(.isHeader)
            OttoText(car.vin ?? "VIN not read yet", .label, color: OttoColors.muted)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private struct HealthBlock: View {
    let health: GarageShown.Health

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            HStack(spacing: OttoSpace.near) {
                if let icon = health.icon {
                    Punched(icon: icon, size: OttoSize.healthIcon)
                        .foregroundStyle(health.tone)
                }
                OttoText(GarageWords.health(health), .state, color: health.tone)
                    .fixedSize(horizontal: false, vertical: true)
                    .accessibilityAddTraits(.isHeader)
            }
            if let line = GarageWords.scanLine(health) {
                OttoText(line, .body, color: OttoColors.muted)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
