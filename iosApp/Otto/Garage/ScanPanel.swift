import SwiftUI

struct ScanActions {
    let onStart: () -> Void
    let onPick: (GarageShown.Adapter) -> Void
    let onOpenAppSettings: () -> Void
    let onDismiss: () -> Void
}

struct ScanPanel: View {
    let scan: GarageShown.Scan
    let actions: ScanActions

    var body: some View {
        Block(head: "Scan") {
            switch scan {
            case .idle:
                OttoText("Plug the adapter in, turn the ignition on, then scan.", .small, color: OttoColors.muted)
                SolidButton(text: "Scan", wide: false, action: actions.onStart)
            case let .searching(adapters):
                ScanSearching(adapters: adapters, actions: actions, pickWord: "Scan")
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
        OttoText("Looking for adapters. Keep the ignition on.", .small, color: OttoColors.muted)
        CallMeter(motion: .thinking)
        ForEach(adapters) { adapter in
            if adapter.id == inUse {
                AdapterRow(adapter: adapter, word: GarageWords.adapterInUse, onPick: nil)
            } else {
                AdapterRow(adapter: adapter, word: pickWord) { actions.onPick(adapter) }
            }
        }
        TextButton(text: "Close", action: actions.onDismiss)
    }
}

struct ScanReading: View {
    let adapter: String

    var body: some View {
        OttoText("Reading the VIN, codes and monitors with \(adapter). Keep the ignition on.", .small, color: OttoColors.muted)
            .fixedSize(horizontal: false, vertical: true)
        CallMeter(motion: .thinking)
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
                OttoText(adapter.name ?? "Unnamed device", .strong)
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
                    SolidButton(text: "App settings", wide: false, action: actions.onOpenAppSettings)
                case "NewStandard":
                    EmptyView()
                default:
                    SolidButton(text: "Try again", wide: false, action: actions.onStart)
                }
                TextButton(text: "Close", action: actions.onDismiss)
            }
        }
        if problem == "NoAdapterFound" {
            OttoText(GarageWords.listingCheck, .small, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
        }
    }
}
