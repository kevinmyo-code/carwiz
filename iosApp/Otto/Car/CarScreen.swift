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
                    SecondButton(text: "Switch", wide: false, action: onSwitch)
                        .padding(.leading, OttoSpace.near)
                }
                ScrollView {
                    VStack(alignment: .leading, spacing: 0) {
                        HealthBlock(health: car.health)
                        if let scan = car.lastScan {
                            CarGauges(scan: scan)
                                .padding(.top, OttoSpace.section)
                        }
                        CodesSection(codes: car.codes)
                            .padding(.top, OttoSpace.section)
                        if !car.history.isEmpty {
                            HistorySection(history: car.history)
                                .padding(.top, OttoSpace.section)
                        }
                        MaintenanceSection(log: car.maintenance)
                            .padding(.top, OttoSpace.section)
                        if let scan = car.lastScan {
                            ReadingsSection(scan: scan)
                                .padding(.top, OttoSpace.section)
                        }
                        CarDetailsSection(about: car.about, onRename: { renaming = true })
                            .padding(.top, OttoSpace.section)
                        ScanPanel(scan: scan, actions: scanActions)
                            .padding(.top, OttoSpace.section)
                    }
                    .padding(.horizontal, OttoSpace.gutter)
                    .padding(.top, OttoSpace.near)
                    .padding(.bottom, OttoSpace.section)
                }
                FootBar {
                    CallButton(text: callLive ? "Return to call" : "Call Otto about \(car.name)", action: onCall)
                }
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
                if let icon {
                    Punched(icon: icon, size: OttoSize.healthIcon)
                        .foregroundStyle(tone)
                }
                OttoText(GarageWords.health(health), .state, color: tone)
                    .accessibilityAddTraits(.isHeader)
            }
            if let line = GarageWords.scanLine(health) {
                OttoText(line, .body, color: OttoColors.muted)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var icon: OttoIcon? {
        switch health {
        case .trouble:
            return .engine
        case .clear:
            return .check
        case .notScanned, .incomplete:
            return nil
        }
    }

    private var tone: Color {
        if case .trouble = health {
            return OttoColors.fault
        }
        return OttoColors.ink
    }
}
