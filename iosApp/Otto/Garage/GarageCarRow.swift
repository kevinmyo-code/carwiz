import SwiftUI

struct GarageCarRow: View {
    let car: GarageShown.Car
    let onOpen: () -> Void
    let onDelete: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            Rectangle().fill(OttoColors.quiet).frame(height: OttoStroke.rule)
            HStack(spacing: 0) {
                Button(action: onOpen) {
                    VStack(alignment: .leading, spacing: OttoSpace.lines) {
                        HStack(spacing: OttoSpace.near) {
                            OttoText(car.name, .heading)
                                .lineLimit(1)
                                .truncationMode(.tail)
                            if car.selected {
                                Tag(text: "Selected")
                            }
                        }
                        if let vin = car.vin {
                            OttoText(vin, .label, color: OttoColors.muted)
                        }
                        HStack(spacing: OttoSpace.near) {
                            Lamp(color: tone)
                            OttoText(GarageWords.health(car.health).uppercased(), .code, color: tone)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.vertical, OttoSpace.row)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel("Open \(car.name)")
                Button(action: onDelete) {
                    Punched(icon: .delete)
                        .foregroundStyle(OttoColors.muted)
                        .frame(width: OttoSize.touch, height: OttoSize.touch)
                }
                .accessibilityLabel("Delete \(car.name)")
            }
            .frame(minHeight: OttoSize.listRow)
            if !car.missing.isEmpty {
                MissingDetailsMarker(missing: car.missing)
            }
        }
    }

    private var tone: Color {
        if case .trouble = car.health {
            return OttoColors.fault
        }
        return OttoColors.ink
    }
}

struct MissingDetailsMarker: View {
    let missing: [String]

    var body: some View {
        HStack(spacing: OttoSpace.row) {
            Tag(text: "Missing")
            OttoText(GarageWords.missing(missing), .small, color: OttoColors.muted)
                .frame(maxWidth: .infinity, alignment: .leading)
        }
        .frame(minHeight: OttoSize.marker)
    }
}
