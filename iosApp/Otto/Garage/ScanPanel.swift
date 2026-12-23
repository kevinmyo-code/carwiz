import SwiftUI

struct ScanActions {
    let onStart: () -> Void
    let onPick: (GarageShown.Adapter) -> Void
    let onOpenAppSettings: () -> Void
    let onDismiss: () -> Void

    static let ignored = ScanActions(onStart: {}, onPick: { _ in }, onOpenAppSettings: {}, onDismiss: {})
}

struct ScanPanel: View {
    let scan: GarageShown.Scan
    let actions: ScanActions

    var body: some View {
        Block(head: Words.scanTitle) {
            switch scan {
            case .idle:
                OttoText(Words.scanIdle, .small, color: OttoColors.muted)
                SolidButton(text: Words.scan, wide: false, action: actions.onStart)
            case let .searching(adapters):
                ScanSearching(adapters: adapters, actions: actions, pickWord: Words.scan)
            case let .seen(adapters):
                ScanSeen(adapters: adapters, actions: actions, pickWord: Words.scan)
            case let .reading(adapter):
                ScanReading(adapter: adapter)
            case let .failed(problem):
                ScanFailed(problem: problem, actions: actions)
            }
        }
    }
}

struct ScanSearching: View {
    let adapters: [GarageShown.Adapter]
    let actions: ScanActions
    let pickWord: String
    var inUse: String? = nil

    var body: some View {
        OttoText(Words.scanSearching, .small, color: OttoColors.muted)
        CallMeter(motion: .thinking, lit: OttoColors.ink, dim: MeterLevels.dimOnPage)
        AdapterRows(adapters: adapters, actions: actions, pickWord: pickWord, inUse: inUse)
        TextButton(text: Words.close, action: actions.onDismiss)
            .padding(.leading, -OttoSpace.row)
    }
}

struct ScanSeen: View {
    let adapters: [GarageShown.Adapter]
    let actions: ScanActions
    let pickWord: String
    var inUse: String? = nil

    var body: some View {
        OttoText(Words.scanSeen, .small, color: OttoColors.muted)
            .fixedSize(horizontal: false, vertical: true)
        AdapterRows(adapters: adapters, actions: actions, pickWord: pickWord, inUse: inUse)
        HStack(spacing: OttoSpace.row) {
            SolidButton(text: Words.searchAgain, wide: false, action: actions.onStart)
            TextButton(text: Words.close, action: actions.onDismiss)
        }
    }
}

private struct AdapterRows: View {
    let adapters: [GarageShown.Adapter]
    let actions: ScanActions
    let pickWord: String
    let inUse: String?

    var body: some View {
        ForEach(adapters) { adapter in
            if adapter.id == inUse {
                AdapterRow(adapter: adapter, word: GarageWords.adapterInUse, onPick: nil)
            } else {
                AdapterRow(adapter: adapter, word: pickWord) { actions.onPick(adapter) }
            }
        }
    }
}

struct ScanReading: View {
    let adapter: String

    var body: some View {
        OttoText(Words.scanReading(adapter), .small, color: OttoColors.muted)
            .fixedSize(horizontal: false, vertical: true)
        ScanSweep()
    }
}

private struct AdapterRow: View {
    let adapter: GarageShown.Adapter
    let word: String
    let onPick: (() -> Void)?

    var body: some View {
        if let onPick {
            Button(action: onPick) {
                row(wordColor: OttoColors.ink)
            }
            .buttonStyle(.plain)
        } else {
            row(wordColor: OttoColors.muted)
        }
    }

    private func row(wordColor: Color) -> some View {
        HStack(spacing: OttoSpace.row) {
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                OttoText(adapter.name ?? Words.adapterUnnamed, .strong)
                OttoText(adapter.id, .small, color: OttoColors.muted)
                    .lineLimit(1)
                    .truncationMode(.middle)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            OttoText(word, .strong, color: wordColor)
        }
        .padding(.horizontal, OttoSpace.gutter)
        .padding(.vertical, OttoSpace.near)
        .frame(minHeight: OttoSize.listRow)
        .background(OttoColors.sunk, in: RoundedRectangle(cornerRadius: OttoRadius.field))
        .contentShape(RoundedRectangle(cornerRadius: OttoRadius.field))
    }
}

struct ScanFailed: View {
    let problem: String
    let actions: ScanActions

    var body: some View {
        let text = GarageWords.problem(problem)
        Banner(title: text.what, line: text.tip) {
            HStack(spacing: OttoSpace.row) {
                switch problem {
                case "NotAllowed":
                    SolidButton(text: Words.appSettings, wide: false, action: actions.onOpenAppSettings)
                case "NewStandard":
                    EmptyView()
                default:
                    SolidButton(text: Words.tryAgain, wide: false, action: actions.onStart)
                }
                TextButton(text: Words.close, action: actions.onDismiss)
            }
        }
        if problem == "NoAdapterFound" {
            OttoText(GarageWords.listingCheck, .small, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
        }
    }
}
