import SwiftUI

struct CarHealth: View {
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
