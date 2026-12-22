import SwiftUI

struct HomeTile: Identifiable {
    let name: String
    let line: String
    let hot: Bool
    let opens: AppScreen

    var id: String { name }
}

extension HomeTile {
    static func all(for car: GarageShown.Car) -> [HomeTile] {
        [
            HomeTile(name: Words.codes, line: HomeWords.codes(car.lastScan), hot: (car.lastScan?.codesCount ?? 0) > 0, opens: .car(car.id)),
            HomeTile(name: Words.maintenance, line: MaintenanceWords.word(car.maintenance.summary), hot: MaintenanceWords.needsAttention(car.maintenance.summary), opens: .maintenance(car.id, .maintenance, back: .home)),
            HomeTile(name: LiveWords.title, line: HomeWords.liveDataLine, hot: false, opens: .liveData(back: .home)),
            HomeTile(name: DriveWords.title, line: HomeWords.driveHistoryLine, hot: false, opens: .driveHistory(car.id, back: .home)),
        ]
    }
}

struct HomeTiles: View {
    let tiles: [HomeTile]
    let onGo: (AppScreen) -> Void

    var body: some View {
        VStack(spacing: OttoSpace.apart) {
            ForEach(rowStarts, id: \.self) { start in
                HStack(spacing: OttoSpace.apart) {
                    ForEach(tiles[start ..< min(start + HomeTiles.perRow, tiles.count)]) { tile in
                        HomeTileKey(tile: tile) { onGo(tile.opens) }
                    }
                }
                .fixedSize(horizontal: false, vertical: true)
            }
        }
    }

    private var rowStarts: [Int] {
        Array(stride(from: 0, to: tiles.count, by: HomeTiles.perRow))
    }

    private static let perRow = 2
}

private struct HomeTileKey: View {
    let tile: HomeTile
    let action: () -> Void
    @Environment(\.dynamicTypeSize) private var textSize

    var body: some View {
        Button(action: action) {
            TileFace {
                VStack(alignment: .leading, spacing: 0) {
                    HStack(alignment: .top, spacing: OttoSpace.near) {
                        OttoText(tile.name, .heading)
                            .lineLimit(grown ? 1 : nil)
                            .minimumScaleFactor(grown ? 0.7 : 1)
                            .fixedSize(horizontal: false, vertical: true)
                            .frame(maxWidth: .infinity, alignment: .leading)
                        Punched(icon: .next, size: OttoSize.chevron)
                            .foregroundStyle(OttoColors.ink)
                    }
                    Spacer(minLength: OttoSpace.near)
                    OttoText(tile.line, .small, color: tile.hot ? OttoColors.fault : OttoColors.muted)
                        .lineLimit(2)
                        .truncationMode(.tail)
                        .fixedSize(horizontal: false, vertical: true)
                }
                .frame(maxWidth: .infinity, minHeight: HomeTileKey.least, maxHeight: .infinity, alignment: .topLeading)
            }
        }
        .buttonStyle(.plain)
        .frame(maxHeight: .infinity)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
    }

    private var grown: Bool {
        textSize > .large
    }

    private static let least: CGFloat = 62
}
