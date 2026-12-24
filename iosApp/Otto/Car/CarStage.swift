import PhotosUI
import SwiftUI
import UIKit

struct CarPhotoActions {
    let onPick: (PhotoPick) -> Void
    let onRemove: () -> Void
    let onCameraRefused: () -> Void
}

struct CarStage: View {
    let car: String
    let photo: CarPhoto?
    let actions: CarPhotoActions
    @State private var shooting = false
    @State private var choosing = false
    @State private var chosen: PhotosPickerItem?

    var body: some View {
        ZStack(alignment: .bottomTrailing) {
            if let photo {
                CarPicture(car: car, photo: photo)
                photoMenu(removes: true) { ChangePhotoFace() }
                    .accessibilityLabel(Words.carPhotoChange)
                    .padding(OttoSpace.row)
            } else {
                noPicture
            }
        }
        .photosPicker(isPresented: $choosing, selection: $chosen, matching: .images)
        .onChange(of: chosen) { _, item in
            guard let item else { return }
            chosen = nil
            actions.onPick(.library(item))
        }
        .fullScreenCover(isPresented: $shooting) {
            CameraPicker(
                onShot: { image in
                    shooting = false
                    actions.onPick(.camera(image))
                },
                onCancel: { shooting = false }
            )
            .ignoresSafeArea()
        }
    }

    private var noPicture: some View {
        VStack(spacing: 0) {
            Punched(icon: .car, size: OttoSize.carOutline)
                .foregroundStyle(OttoColors.muted)
            photoMenu(removes: false) { SolidLabel(text: Words.carPhotoAdd) }
        }
        .padding(OttoSpace.block)
        .frame(maxWidth: .infinity, minHeight: OttoSize.carStage)
        .background(OttoColors.sunk, in: RoundedRectangle(cornerRadius: OttoRadius.block))
    }

    private func openCamera() {
        CameraAccess.open({ shooting = true }, refused: actions.onCameraRefused)
    }

    private func photoMenu<Face: View>(removes: Bool, @ViewBuilder face: () -> Face) -> some View {
        Menu {
            if UIImagePickerController.isSourceTypeAvailable(.camera) {
                Button(AboutCarWords.takePhoto, action: openCamera)
            }
            Button(AboutCarWords.choosePhoto) { choosing = true }
            if removes {
                Button(AboutCarWords.removePhoto, role: .destructive, action: actions.onRemove)
            }
        } label: {
            face()
        }
    }
}

private struct ChangePhotoFace: View {
    var body: some View {
        Punched(icon: .photo)
            .foregroundStyle(OttoColors.ink)
            .frame(width: OttoSize.touch, height: OttoSize.touch)
            .background(OttoColors.card, in: Circle())
            .contentShape(Circle())
    }
}

private struct CarPicture: View {
    let car: String
    let photo: CarPhoto
    @State private var image: UIImage?

    var body: some View {
        OttoColors.sunk
            .frame(height: OttoSize.carStage)
            .frame(maxWidth: .infinity)
            .overlay {
                if let image {
                    Image(uiImage: image)
                        .resizable()
                        .scaledToFill()
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: OttoRadius.block))
            .allowsHitTesting(false)
            .accessibilityElement()
            .accessibilityLabel(Words.carPhotoOf(car))
            .accessibilityAddTraits(.isImage)
            .task(id: photo) {
                image = await photo.image(longEdge: CarPhoto.fullEdge)
            }
    }
}
