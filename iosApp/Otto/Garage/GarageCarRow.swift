import SwiftUI
import UIKit

struct GarageCarRow: View {
    let car: GarageShown.Car
    let onOpen: () -> Void
    let onEditDetails: () -> Void
    let onDelete: (() -> Void)?

    var body: some View {
        VStack(spacing: OttoSpace.apart) {
            ZStack(alignment: .bottomTrailing) {
                Button(action: onOpen) {
                    HStack(alignment: .top, spacing: OttoSpace.row) {
                        if let photo = car.photo {
                            CarPhotoThumbnail(photo: photo)
                        }
                        VStack(alignment: .leading, spacing: OttoSpace.tight) {
                            CarNameLine(name: car.name, selected: car.selected)
                                .padding(.trailing, OttoSpace.row)
                            if let vin = car.vin {
                                OttoText(vin, .small, color: OttoColors.muted)
                            }
                            healthLine
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.leading, OttoSpace.block)
                    .padding(.top, OttoSpace.block)
                    .padding(.trailing, OttoSpace.near)
                    .padding(.bottom, OttoSpace.near)
                    .contentShape(RoundedRectangle(cornerRadius: OttoRadius.block))
                }
                .buttonStyle(.plain)
                .accessibilityLabel(Words.openCar(car.name))
                if let onDelete {
                    Button(action: onDelete) {
                        Punched(icon: .delete)
                            .foregroundStyle(OttoColors.muted)
                            .frame(width: OttoSize.touch, height: OttoSize.touch)
                    }
                    .accessibilityLabel(Words.deleteCar(car.name))
                    .padding(.trailing, OttoSpace.near)
                    .padding(.bottom, OttoSpace.near)
                }
            }
            .pickBlock(selected: car.selected)
            if !car.missing.isEmpty {
                MissingDetailsMarker(missing: car.missing, onOpen: onEditDetails)
            }
        }
    }

    private var healthLine: some View {
        HStack(spacing: OttoSpace.near) {
            if let icon = car.health.icon {
                Punched(icon: icon, size: OttoSize.carHealthIcon)
                    .foregroundStyle(car.health.tone)
            }
            OttoText(GarageWords.health(car.health), .label, color: car.health.tone)
            Spacer(minLength: OttoSize.touch)
        }
        .frame(minHeight: OttoSize.touch)
    }
}

private struct CarPhotoThumbnail: View {
    let photo: CarPhoto
    @State private var image: UIImage?

    var body: some View {
        ZStack {
            OttoColors.sunk
            if let image {
                Image(uiImage: image)
                    .resizable()
                    .scaledToFill()
            }
        }
        .frame(width: OttoSize.thumbnail, height: OttoSize.thumbnail)
        .clipShape(RoundedRectangle(cornerRadius: OttoRadius.thumbnail))
        .accessibilityHidden(true)
        .task(id: photo) {
            image = await photo.image(longEdge: CarPhoto.thumbnailEdge)
        }
    }
}
