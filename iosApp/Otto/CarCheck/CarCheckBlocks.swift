import SwiftUI

struct CarCheckBlocks: View {
    let check: CheckShown
    let scan: GarageShown.Scan
    let actions: CarCheckActions

    var body: some View {
        if let found = check.found {
            CheckedCarBlocks(check: check, found: found, scan: scan, actions: actions)
        } else {
            CheckStartBlock(check: check, scan: scan, actions: actions)
        }
    }
}

private struct CheckStartBlock: View {
    let check: CheckShown
    let scan: GarageShown.Scan
    let actions: CarCheckActions

    var body: some View {
        Block(spacing: OttoSpace.row) {
            OttoText(Words.checkTitle, .state)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)
            if check.callLive {
                Quiet(text: Words.checkOnCall)
            } else if let entry = check.entry {
                OttoText(Words.checkWhere, .body)
                    .fixedSize(horizontal: false, vertical: true)
                ReasonChoice(picked: check.reason, onReason: actions.onReason)
                VinAsk(entry: entry, actions: actions)
                TonalButton(text: Words.checkRead, action: actions.read.onStart)
                ReadNotice(step: check.step, actions: actions)
            } else {
                CheckProgress(step: check.step, scan: scan, read: actions.read)
            }
            Quiet(text: GarageWords.anotherCarLine)
        }
    }
}

private struct CheckedCarBlocks: View {
    let check: CheckShown
    let found: CheckShown.Car
    let scan: GarageShown.Scan
    let actions: CarCheckActions

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.apart) {
            CheckHeadlineBlock(found: found, actions: actions)
            if case .lookingUp = check.step {
                Block {
                    CheckProgress(step: check.step, scan: scan, read: actions.read)
                }
            }
            if let entry = check.entry {
                VinEntryBlock(entry: entry, canKeep: found.canKeepVin, actions: actions)
            }
            if let vins = found.differingVins {
                DifferingVinsBlock(vins: vins, buying: check.reason == .buying, onFix: actions.onFixVin)
            }
            says
            if let reports = found.reports {
                CheckReportsBlock(reports: reports, onAgain: actions.onReportsAgain)
            }
            if !found.sites.isEmpty {
                BeforeYouPayBlock(sites: found.sites)
            }
            if found.asksReason {
                Block {
                    ReasonChoice(picked: nil, onReason: actions.onReason)
                }
            }
            if !check.callLive {
                TextButton(text: Words.checkAnother, action: actions.onStartOver)
            }
            Quiet(text: GarageWords.anotherCarLine)
                .padding(.horizontal, OttoSpace.row)
        }
    }

    @ViewBuilder private var says: some View {
        if let car = found.carSays {
            CarSaysBlock(car: car, check: check, scan: scan, actions: actions)
            vinSays
        } else {
            vinSays
            CarToReadBlock(check: check, scan: scan, actions: actions)
        }
    }

    @ViewBuilder private var vinSays: some View {
        if let vin = found.vinSays {
            VinSaysBlock(vin: vin, buying: check.reason == .buying, onLookUpAgain: actions.onLookUpAgain)
        }
    }
}

private struct CheckHeadlineBlock: View {
    let found: CheckShown.Car
    let actions: CarCheckActions

    var body: some View {
        let text = CheckWords.headline(found.headline)
        StatusBlock(tone: found.alarm ? .alert : .plain, icon: nil, word: text.word, line: text.line, foot: fixButton)
    }

    private var fixButton: AnyView? {
        switch found.fix {
        case .lookUpAgain?:
            return AnyView(SolidButton(text: Words.tryAgain, action: actions.onLookUpAgain))
        case .fixVin?:
            return AnyView(SolidButton(text: Words.checkFixVin, action: actions.onFixVin))
        case nil:
            return nil
        }
    }
}

private struct VinEntryBlock: View {
    let entry: CheckShown.Entry
    let canKeep: Bool
    let actions: CarCheckActions

    var body: some View {
        Block(spacing: OttoSpace.row) {
            VinAsk(entry: entry, actions: actions)
            if canKeep {
                TextButton(text: Words.cancel, action: actions.onKeepVin)
                    .padding(.leading, -OttoSpace.row)
            }
        }
    }
}

private struct VinAsk: View {
    let entry: CheckShown.Entry
    let actions: CarCheckActions

    var body: some View {
        CheckVinField(text: entry.text, onChange: actions.onType, help: Words.checkVinHelp, wrong: entry.trouble.map(CheckWords.trouble))
        if case let .ownCar(id, name)? = entry.trouble {
            SolidButton(text: Words.openCar(name)) { actions.onOpenCar(id) }
        } else {
            SolidButton(text: Words.checkLookUp, enabled: !entry.text.allSatisfy(\.isWhitespace), action: actions.onLookUp)
        }
    }
}

private struct ReasonChoice: View {
    let picked: CheckShown.Reason?
    let onReason: (CheckShown.Reason) -> Void

    var body: some View {
        SegmentedChoice(parts: ReasonChoice.offered, picked: picked, word: CheckWords.reason) { reason in
            if let reason {
                onReason(reason)
            }
        }
    }

    private static let offered: [CheckShown.Reason] = [.buying, .friend]
}
