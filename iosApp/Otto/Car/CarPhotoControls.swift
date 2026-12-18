import PhotosUI
import SwiftUI
import UIKit

struct CarPhotoControls: View {
    let photo: CarPhoto?
    let onPick: (PhotoPick) -> Void
    let onRemove: () -> Void
    @State private var chosen: PhotosPickerItem?
    @State private var shooting = false

    var body: some View {
        VStack(spacing: OttoSpace.near) {
            if let photo {
                CarPhotoFull(photo: photo)
                TonalButton(text: AboutCarWords.removePhoto, action: onRemove)
            } else {
                if UIImagePickerController.isSourceTypeAvailable(.camera) {
                    TonalButton(text: AboutCarWords.takePhoto) { shooting = true }
                }
                PhotosPicker(selection: $chosen, matching: .images) {
                    TonalLabel(text: AboutCarWords.choosePhoto)
                }
                .buttonStyle(.plain)
            }
        }
        .onChange(of: chosen) { _, item in
            guard let item else { return }
            chosen = nil
            onPick(.library(item))
        }
        .fullScreenCover(isPresented: $shooting) {
            CameraPicker(
                onShot: { image in
                    shooting = false
                    onPick(.camera(image))
                },
                onCancel: { shooting = false }
            )
            .ignoresSafeArea()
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
