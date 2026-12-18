import SwiftUI

struct HomeCarBlocks: View {
    let home: GarageShown.Home
    let onOpenCar: (GarageShown.Car) -> Void
    let onGarage: () -> Void

    var body: some View {
        switch home {
        case let .own(car):
            OwnCarBlocks(car: car, facts: HomeFacts(car: car)) { onOpenCar(car) }
        case .another:
            NoteBlock(word: GarageWords.anotherCar, line: GarageWords.anotherCarLine, onOpen: onGarage)
        case .none:
            NoteBlock(word: HomeWords.noCar, line: HomeWords.noCarLine, onOpen: onGarage)
        }
    }
}

private struct OwnCarBlocks: View {
    let car: GarageShown.Car
    let facts: HomeFacts
    let onOpen: () -> Void

    var body: some View {
        VStack(spacing: OttoSpace.apart) {
            status
            if !car.missing.isEmpty {
                MissingDetailsMarker(missing: car.missing, onOpen: onOpen)
            }
            if let top = facts.topCode {
                Button(action: onOpen) {
                    Tile(label: HomeWords.topCode, value: top.code, valueType: .code, line: top.meaning)
                        .contentShape(RoundedRectangle(cornerRadius: OttoRadius.tile))
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(.isButton)
            }
        }
    }

    private var status: some View {
        Button(action: onOpen) {
            StatusBlock(
                tone: facts.health.inTrouble ? .alert : .plain,
                icon: facts.health.icon,
                word: GarageWords.health(facts.health),
                line: GarageWords.scanLine(facts.health),
                stats: HomeWords.stats(facts)
            )
            .contentShape(RoundedRectangle(cornerRadius: OttoRadius.block))
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
        .accessibilityHint("Opens the car")
    }
}

private struct NoteBlock: View {
    let word: String
    let line: String
    let onOpen: () -> Void

    var body: some View {
        Button(action: onOpen) {
            VStack(alignment: .leading, spacing: OttoSpace.tight) {
                OttoText(word, .subtitle)
                    .accessibilityAddTraits(.isHeader)
                OttoText(line, .body, color: OttoColors.muted)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.vertical, OttoSpace.block)
            .padding(.horizontal, StatusBlock.sides)
            .background(OttoColors.card, in: RoundedRectangle(cornerRadius: OttoRadius.block))
            .contentShape(RoundedRectangle(cornerRadius: OttoRadius.block))
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityHint("Opens the garage")
    }
}
