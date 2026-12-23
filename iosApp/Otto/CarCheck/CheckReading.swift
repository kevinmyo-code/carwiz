import SwiftUI

struct CheckProgress: View {
    let step: CheckShown.Step
    let scan: GarageShown.Scan
    let read: ScanActions

    var body: some View {
        if case .lookingUp = step {
            Quiet(text: Words.checkLookingUp)
            CallMeter(motion: .thinking, lit: OttoColors.ink, dim: MeterLevels.dimOnPage)
        } else {
            switch scan {
            case let .reading(adapter):
                ScanReading(adapter: adapter)
            case .searching:
                ScanSearching(adapters: [], actions: read, pickWord: Words.scan)
            case .idle, .seen, .failed:
                Quiet(text: Words.scanSearching)
                CallMeter(motion: .thinking, lit: OttoColors.ink, dim: MeterLevels.dimOnPage)
            }
        }
    }
}

struct ReadAsk: View {
    let check: CheckShown
    let scan: GarageShown.Scan
    let word: String
    let actions: CarCheckActions

    var body: some View {
        if check.callLive {
            Quiet(text: Words.checkOnCall)
        } else {
            switch check.step {
            case .waiting:
                TonalButton(text: word, action: actions.read.onStart)
            case .lookingUp:
                TonalButton(text: word, enabled: false, action: actions.read.onStart)
            case .reading:
                CheckProgress(step: check.step, scan: scan, read: actions.read)
            case .readFailed, .noneNamed, .notFinished, .lastInOwnCar, .readOwnCar:
                ReadNotice(step: check.step, actions: actions)
            }
        }
    }
}

struct ReadNotice: View {
    let step: CheckShown.Step
    let actions: CarCheckActions

    var body: some View {
        switch step {
        case .waiting, .lookingUp, .reading:
            EmptyView()
        case let .readFailed(problem):
            ScanFailed(problem: problem, actions: actions.read)
        case .noneNamed:
            StopBanner(title: Words.checkNoneNamed, line: Words.checkNoneNamedLine, next: Words.checkPickAdapter, onNext: actions.onOpenAdapter, onClose: actions.read.onDismiss)
        case .notFinished:
            StopBanner(title: Words.checkNotFinished, line: Words.checkNotFinishedLine, next: Words.tryAgain, onNext: actions.read.onStart, onClose: actions.read.onDismiss)
        case let .lastInOwnCar(name):
            StopBanner(
                title: Words.checkLastInOwnCar(name),
                line: Words.checkLastInOwnCarLine,
                next: Words.checkInThisCar,
                close: Words.checkNotInThisCar,
                onNext: actions.read.onStart,
                onClose: actions.read.onDismiss
            )
        case let .readOwnCar(id, name):
            StopBanner(title: Words.checkOwnCarRead(name), line: Words.checkOwnCarReadLine, next: Words.openCar(name), onNext: { actions.onOpenCar(id) }, onClose: actions.read.onDismiss)
        }
    }
}

private struct StopBanner: View {
    let title: String
    let line: String
    let next: String
    var close = Words.close
    let onNext: () -> Void
    let onClose: () -> Void

    var body: some View {
        Banner(title: title, line: line) {
            HStack(spacing: OttoSpace.row) {
                SolidButton(text: next, wide: false, action: onNext)
                TextButton(text: close, action: onClose)
            }
        }
    }
}
