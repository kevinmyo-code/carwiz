import SwiftUI
import UIKit

struct CarPhotoControls: View {
    let photo: CarPhoto?
    let onPick: (PhotoPick) -> Void
    let onRemove: () -> Void

    var body: some View {
        VStack(spacing: OttoSpace.near) {
            if let photo {
                CarPhotoFull(photo: photo)
                TonalButton(text: AboutCarWords.removePhoto, action: onRemove)
            } else {
                PhotoPickButtons(take: AboutCarWords.takePhoto, choose: AboutCarWords.choosePhoto, onPick: onPick)
            }
        }
    }
}

private struct CarPhotoFull: View {
    let photo: CarPhoto
    @State private var image: UIImage?

    var body: some View {
        ZStack {
            if let image {
                Image(uiImage: image)
                    .resizable()
                    .scaledToFit()
            } else {
                Rectangle()
                    .fill(OttoColors.sunk)
                    .aspectRatio(CarPhotoFull.placeholderRatio, contentMode: .fit)
            }
        }
        .frame(maxWidth: .infinity)
        .clipShape(RoundedRectangle(cornerRadius: OttoRadius.field))
        .accessibilityHidden(true)
        .task(id: photo) {
            image = await photo.image(longEdge: CarPhoto.fullEdge)
        }
    }

    private static let placeholderRatio: CGFloat = 4 / 3
}
