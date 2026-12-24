import SwiftUI

struct CodesScreen: View {
    let car: GarageShown.Car
    let step: CodesStep
    let onScan: () -> Void
    let onClear: () -> Void
    let onConfirm: () -> Void
    let onCancel: () -> Void
    let onOpenCode: (CarCodes.Row) -> Void
    let onShareScan: () -> Void
    let onAdapter: () -> Void
    let onBack: () -> Void

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: onBack) {
                    Spacer(minLength: 0)
                }
                ScreenTitle(Words.codesTitle, line: line)
                ScrollView {
                    VStack(alignment: .leading, spacing: OttoSpace.apart) {
                        if step.busy {
                            Block { ScanSweep() }
                        }
                        if case let .told(told) = step {
                            ToldBlock(told: told, onAdapter: onAdapter)
                        }
                        CodesSection(codes: car.codes, onOpen: onOpenCode)
                        if car.lastScan != nil {
                            Block {
                                OpenPageRow(name: Words.shareScan, line: Words.shareScanLine, action: onShareScan)
                            }
                        }
                        if !car.selected {
                            Note(text: Words.clearOnlySelected(car.name), line: nil)
                        }
                    }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.bottom, OttoSpace.section)
                }
                CodesButtons(enabled: step.free, onScan: onScan, onClear: car.selected && car.lastScan != nil ? onClear : nil)
                .environment(\.footButtons, true)
                .padding(.horizontal, OttoSpace.edge)
                .padding(.top, OttoSpace.near)
                .padding(.bottom, OttoSize.callPillFoot)
            }
            if case let .asking(stored) = step {
                ClearSheet(stored: stored, onConfirm: onConfirm, onCancel: onCancel)
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    private var line: String {
        switch step {
        case .scanning:
            return Words.codesScanning
        case .checking:
            return Words.codesChecking
        case .clearing:
            return Words.codesClearing
        case .idle, .asking, .told:
            guard let scanned = car.lastScan?.scanned else { return Words.codesNotScanned }
            return Words.codesScanned(GarageWords.ago(scanned))
        }
    }
}

private struct ToldBlock: View {
    let told: CodesStep.Told
    let onAdapter: () -> Void

    var body: some View {
        Block {
            OttoText(told.title, .heading)
                .accessibilityAddTraits(.isHeader)
            OttoText(told.body, .body)
                .fixedSize(horizontal: false, vertical: true)
            if told.needsAdapter {
                TonalButton(text: Words.adapterTitle, action: onAdapter)
            }
        }
        .onAppear { AccessibilityNotification.Announcement(told.body).post() }
    }
}

private struct ClearSheet: View {
    let stored: [CodesStep.Stored]
    let onConfirm: () -> Void
    let onCancel: () -> Void

    var body: some View {
        Sheet(title: Words.clearCodesTitle, onDismiss: onCancel) {
            OttoText(Words.clearCodesStored(stored.count), .lead)
                .fixedSize(horizontal: false, vertical: true)
            VStack(alignment: .leading, spacing: 0) {
                ForEach(Array(stored.enumerated()), id: \.element.id) { index, code in
                    if index > 0 {
                        RowRule()
                    }
                    VStack(alignment: .leading, spacing: OttoSpace.tight) {
                        OttoText(code.code, .code)
                        OttoText(code.meaning, .body)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    .padding(.vertical, OttoSpace.row)
                    .accessibilityElement(children: .combine)
                }
            }
            OttoText(Words.clearCodesWarning(stored.count), .lead)
                .fixedSize(horizontal: false, vertical: true)
        } buttons: {
            TonalButton(text: Words.cancel, action: onCancel)
            SolidButton(text: Words.clearCodes, action: onConfirm)
        }
    }
}
