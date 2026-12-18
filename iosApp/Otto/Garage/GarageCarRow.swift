import SwiftUI

struct GarageCarRow: View {
    let car: GarageShown.Car
    let onOpen: () -> Void
    let onDelete: () -> Void

    var body: some View {
        VStack(spacing: OttoSpace.apart) {
            HStack(spacing: 0) {
                Button(action: onOpen) {
                    VStack(alignment: .leading, spacing: OttoSpace.lines) {
                        HStack(spacing: OttoSpace.near) {
                            OttoText(car.name, .subtitle)
                                .lineLimit(1)
                                .truncationMode(.tail)
                            if car.selected {
                                Chip(text: "Selected", tone: .selected)
                            }
                        }
                        if let vin = car.vin {
                            OttoText(vin, .label, color: OttoColors.muted)
                        }
                        HStack(spacing: OttoSpace.near) {
                            Lamp(color: car.health.tone)
                            OttoText(GarageWords.health(car.health), .strong, color: car.health.tone)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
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
            .padding(.vertical, OttoSpace.block)
            .padding(.leading, OttoSpace.block)
            .padding(.trailing, OttoSpace.near)
            .background(OttoColors.card, in: RoundedRectangle(cornerRadius: OttoRadius.block))
            .overlay {
                if car.selected {
                    RoundedRectangle(cornerRadius: OttoRadius.block)
                        .strokeBorder(OttoColors.ink, lineWidth: OttoStroke.selectedRing)
                }
            }
            if !car.missing.isEmpty {
                MissingDetailsMarker(missing: car.missing, onOpen: onOpen)
            }
        }
    }
}
