import SwiftUI

struct HomeCarBlocks: View {
    let home: GarageShown.Home
    let check: CheckShown
    let scan: GarageShown.Scan
    let checkActions: CarCheckActions
    let onGo: (AppScreen) -> Void

    var body: some View {
        switch home {
        case let .own(car):
            VStack(spacing: OttoSpace.apart) {
                HomeStatusBlock(car: car)
                    .id(car.id)
                if !car.missing.isEmpty {
                    MissingDetailsMarker(missing: car.missing, onOpen: { onGo(.editDetails(car.id, back: .home)) })
                }
                HomeTiles(tiles: HomeTile.all(for: car), onGo: onGo)
            }
        case .another:
            CarCheckBlocks(check: check, scan: scan, actions: checkActions)
        case .none:
            NoteBlock(word: HomeWords.noCar, line: HomeWords.noCarLine)
        }
    }
}

private struct HomeStatusBlock: View {
    let car: GarageShown.Car

    var body: some View {
        StatusFace(word: GarageWords.health(car.health)) {
            VStack(alignment: .leading, spacing: OttoSpace.tight) {
                HStack(spacing: OttoSpace.row) {
                    if let icon = car.health.icon {
                        StatusIcon(icon: icon)
                    }
                    OttoText(GarageWords.health(car.health), .state, color: tone.ink)
                        .fixedSize(horizontal: false, vertical: true)
                        .accessibilityAddTraits(.isHeader)
                }
                if let line = HomeWords.status(car) {
                    OttoText(line, .body, color: tone.ink)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            .foregroundStyle(tone.ink)
            .accessibilityElement(children: .combine)
        }
        .padding(.vertical, OttoSpace.block)
        .padding(.horizontal, StatusBlock.sides)
        .background { StatusFill(tone: tone) }
    }

    private var tone: StatusBlock.Tone {
        car.health.inTrouble ? .alert : .plain
    }
}

private struct NoteBlock: View {
    let word: String
    let line: String

    var body: some View {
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
        .accessibilityElement(children: .combine)
    }
}
