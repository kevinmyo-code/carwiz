import SwiftUI

struct CarDetailsSection: View {
    let about: AboutCar
    let photo: CarPhoto?
    let onPhoto: (PhotoPick) -> Void
    let onRemovePhoto: () -> Void
    let onRename: () -> Void
    @Environment(\.moves) private var moves
    @State private var settled: Set<String>

    init(about: AboutCar, photo: CarPhoto?, onPhoto: @escaping (PhotoPick) -> Void, onRemovePhoto: @escaping () -> Void, onRename: @escaping () -> Void) {
        self.about = about
        self.photo = photo
        self.onPhoto = onPhoto
        self.onRemovePhoto = onRemovePhoto
        self.onRename = onRename
        _settled = State(initialValue: Set(AboutCarWords.known(about.details).map(\.id)))
    }

    var body: some View {
        Block(head: AboutCarWords.title, note: decoded ? AboutCarWords.notAsked : nil) {
            CarPhotoControls(photo: photo, onPick: onPhoto, onRemove: onRemovePhoto)
            lookup
            ForEach(Array(known.enumerated()), id: \.element.id) { index, row in
                FoundRow(label: row.label, value: row.value, source: row.source, ruled: index > 0)
                    .transition(.found(place: placeAmongNew(row), moves: moves))
            }
            if let reading = about.odometer {
                FoundRow(label: AboutCarWords.odometerLabel, value: AboutCarWords.odometer(reading), source: AboutCarWords.read(reading), ruled: !known.isEmpty)
                    .transition(.found(place: known.filter { !settled.contains($0.id) }.count, moves: moves))
            }
            TextButton(text: AboutCarWords.rename, action: onRename)
                .padding(.leading, -OttoSpace.row)
        }
        .onChange(of: known.map(\.id)) { _, labels in settled = Set(labels) }
    }

    private func placeAmongNew(_ row: KnownDetail) -> Int {
        known.filter { !settled.contains($0.id) }.firstIndex { $0.id == row.id } ?? 0
    }

    private var decoded: Bool {
        if case .decoded = about.lookup {
            return true
        }
        return false
    }

    private var known: [KnownDetail] {
        AboutCarWords.known(about.details)
    }

    @ViewBuilder private var lookup: some View {
        switch about.lookup {
        case .needsVin:
            Muted(text: AboutCarWords.needsVin)
        case .notNeeded:
            EmptyView()
        case .pending:
            Muted(text: AboutCarWords.pending)
                .modifier(Breathing(lowest: CarDetailsSection.lookingUpLowest))
        case .unreachable:
            Plain(text: AboutCarWords.unreachable)
        case .badAnswer:
            Plain(text: AboutCarWords.badAnswer)
        case .unknownVin:
            Plain(text: AboutCarWords.unknownVin)
        case let .decoded(warnings):
            ForEach(warnings, id: \.self) { warning in
                Banner(title: AboutCarWords.warning(warning), line: nil) { EmptyView() }
            }
        }
    }

    private static let lookingUpLowest = 0.5
}

private struct Muted: View {
    let text: String

    var body: some View {
        OttoText(text, .small, color: OttoColors.muted)
            .fixedSize(horizontal: false, vertical: true)
    }
}

private struct Plain: View {
    let text: String

    var body: some View {
        OttoText(text, .body)
            .fixedSize(horizontal: false, vertical: true)
    }
}
