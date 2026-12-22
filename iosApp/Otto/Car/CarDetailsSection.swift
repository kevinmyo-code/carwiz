import SwiftUI

struct CarDetailsSection: View {
    let car: GarageShown.Car
    let onPhoto: (PhotoPick) -> Void
    let onRemovePhoto: () -> Void
    let onRename: () -> Void
    let onTypeVin: () -> Void
    @Environment(\.moves) private var moves
    @State private var settled: Set<String>
    @State private var onScreen = false

    init(car: GarageShown.Car, onPhoto: @escaping (PhotoPick) -> Void, onRemovePhoto: @escaping () -> Void, onRename: @escaping () -> Void, onTypeVin: @escaping () -> Void) {
        self.car = car
        self.onPhoto = onPhoto
        self.onRemovePhoto = onRemovePhoto
        self.onRename = onRename
        self.onTypeVin = onTypeVin
        _settled = State(initialValue: Set(AboutCarWords.known(car.about.details).map(\.id)))
    }

    var body: some View {
        Block(head: AboutCarWords.title, note: decoded ? AboutCarWords.notAsked : nil) {
            CarPhotoControls(photo: car.photo, onPick: onPhoto, onRemove: onRemovePhoto)
            lookup
            if let vin = car.vin {
                FoundRow(label: AboutCarWords.vinLabel, value: vin, source: AboutCarWords.vinSource(fromCar: car.vinFromCar), ruled: false, face: CarDetailsSection.vinFace)
            }
            ForEach(Array(known.enumerated()), id: \.element.id) { index, row in
                FoundRow(label: row.label, value: row.value, source: row.source, ruled: car.vin != nil || index > 0)
                    .arrivesAsFound(place: placeAmongNew(row), when: moves && onScreen)
            }
            if let reading = about.odometer {
                FoundRow(label: AboutCarWords.odometerLabel, value: AboutCarWords.odometer(reading), source: AboutCarWords.read(reading), ruled: car.vin != nil || !known.isEmpty)
                    .arrivesAsFound(place: known.filter { !settled.contains($0.id) }.count, when: moves && onScreen)
            }
            ViewThatFits(in: .horizontal) {
                HStack(spacing: 0) { buttons }
                VStack(alignment: .leading, spacing: 0) { buttons }
            }
            .padding(.leading, -OttoSpace.row)
        }
        .onAppear { onScreen = true }
        .onChange(of: known.map(\.id)) { _, labels in settled = Set(labels) }
    }

    private static let vinFace = OttoType.code.sized(15, line: 22)

    private var about: AboutCar {
        car.about
    }

    @ViewBuilder private var buttons: some View {
        TextButton(text: AboutCarWords.rename, action: onRename)
        if car.vinChangeable {
            TextButton(text: car.vin == nil ? AboutCarWords.typeVin : AboutCarWords.changeVin, action: onTypeVin)
        }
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
