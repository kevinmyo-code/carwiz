import SwiftUI

struct CarToReadBlock: View {
    let check: CheckShown
    let scan: GarageShown.Scan
    let actions: CarCheckActions

    var body: some View {
        Block(head: Words.vinFromCar, spacing: OttoSpace.row) {
            Quiet(text: Words.checkPlugIn)
            ReadAsk(check: check, scan: scan, word: Words.checkRead, actions: actions)
        }
    }
}

struct CarSaysBlock: View {
    let car: CheckShown.CarSays
    let check: CheckShown
    let scan: GarageShown.Scan
    let actions: CarCheckActions

    var body: some View {
        Block(head: Words.vinFromCar, spacing: 0) {
            codes
            if let checks = car.selfChecks {
                FactRow(name: Words.checkSelfChecks, value: CheckWords.selfChecks(checks))
            }
            if let since = car.sinceClear {
                FactRow(name: Words.checkLastCleared, value: CheckWords.sinceClear(since))
            }
            FactRow(name: Words.checkMileage, value: CheckWords.mileage(car.mileage))
            if let note = car.vinNote {
                FactRow(name: Words.detailVin, value: CheckWords.vinNote(note))
            }
            VStack(alignment: .leading, spacing: OttoSpace.row) {
                ReadAsk(check: check, scan: scan, word: Words.checkReadAgain, actions: actions)
            }
            .padding(.top, OttoSpace.row)
        }
    }

    @ViewBuilder private var codes: some View {
        FactRow(name: Words.checkCodesNow, value: CheckWords.codesNow(car.codes))
        ForEach(Array((car.codes ?? []).enumerated()), id: \.offset) { _, code in
            FoundCodeRow(code: code)
        }
        if car.storedNotRead {
            FactRow(name: Words.checkStoredCodes, value: Words.shareScanNotRead)
        }
        if car.bmwNotRead {
            FactRow(name: Words.bmwCodes, value: Words.shareScanNotRead)
        }
    }
}

private struct FoundCodeRow: View {
    let code: CheckShown.FoundCode

    var body: some View {
        VStack(spacing: 0) {
            RowRule()
            VStack(alignment: .leading, spacing: OttoSpace.tight) {
                HStack {
                    OttoText(code.code, .code)
                    Spacer()
                    if code.pending {
                        Chip(text: Words.codeKindPending, tone: .neutral)
                    }
                }
                OttoText(code.meaning, .body)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.vertical, OttoSpace.row)
            .accessibilityElement(children: .combine)
            if let repair = code.repair {
                CodeRepairLines(repair: repair)
            }
        }
    }
}

private struct CodeRepairLines: View {
    let repair: CheckShown.CodeRepair
    @State private var open = false

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            TextButton(text: open ? Words.checkRepairHide : Words.checkRepair) { open.toggle() }
            if open {
                OttoText(Words.codeFixCost(repair.costLow, repair.costHigh), .strong)
                    .fixedSize(horizontal: false, vertical: true)
                Muted(text: Words.codeCauses)
                VStack(spacing: 0) {
                    ForEach(Array(repair.causes.enumerated()), id: \.offset) { index, cause in
                        NumberedRow(number: index + 1, title: cause, ruled: index > 0)
                    }
                }
                Muted(text: Words.codeFix)
                Plain(text: repair.fix)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.bottom, open ? OttoSpace.row : 0)
    }
}
