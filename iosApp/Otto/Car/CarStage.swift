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
    let in3d: CarIn3d?
    let onPart: (_ spot: String, _ onClose: @escaping () -> Void) -> Void
    let onPaint: () -> Void
    @State private var shooting = false
    @State private var choosing = false
    @State private var chosen: PhotosPickerItem?
    @State private var stopped: String?

    var body: some View {
        VStack(spacing: 0) {
            ZStack(alignment: .bottomTrailing) {
                if photo == nil, in3d == nil {
                    noPicture
                } else {
                    picture
                    photoMenu(removes: photo != nil) { ChangePhotoFace() }
                        .accessibilityLabel(photo == nil ? Words.carPhotoAdd : Words.carPhotoChange)
                        .padding(OttoSpace.row)
                }
            }
            if let model {
                if stopped == model.shown.file {
                    TextButton(text: Words.car3dReload) { stopped = nil }
                } else if !model.shown.paintPicked {
                    TextButton(text: Words.car3dPaintPick, action: onPaint)
                }
            }
        }
        .photosPicker(isPresented: $choosing, selection: $chosen, matching: .images)
        .onChange(of: chosen) { _, item in
            guard let item else { return }
            chosen = nil
            pick(.library(item))
        }
        .fullScreenCover(isPresented: $shooting) {
            CameraPicker(
                onShot: { image in
                    shooting = false
                    pick(.camera(image))
                },
                onCancel: { shooting = false }
            )
            .ignoresSafeArea()
        }
    }

    private var model: CarIn3d? {
        guard let in3d, photo == nil || !in3d.shown.photoInstead else { return nil }
        return in3d
    }

    private var picture: some View {
        Group {
            if let shown = model?.shown, shown.file != stopped {
                CarTurntable(car: car, file: shown.file, paint: shown.paint, due: shown.due, onPart: onPart, onStop: { stopped = shown.file })
                    .frame(height: OttoSize.carStage)
                    .id(shown.file)
            } else if let photo {
                CarPicture(car: car, photo: photo)
            } else {
                Punched(icon: .car, size: OttoSize.carOutline)
                    .foregroundStyle(OttoColors.muted)
                    .frame(maxWidth: .infinity, minHeight: OttoSize.carStage)
                    .background(OttoColors.sunk)
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: OttoRadius.block))
    }

    private func pick(_ photo: PhotoPick) {
        in3d?.onPhotoInstead(true)
        actions.onPick(photo)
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
            if let in3d, photo != nil {
                Button(in3d.shown.photoInstead ? Words.car3dShow : Words.car3dShowPhoto) { in3d.onPhotoInstead(!in3d.shown.photoInstead) }
            }
            if UIImagePickerController.isSourceTypeAvailable(.camera) {
                Button(AboutCarWords.takePhoto, action: openCamera)
            }
            Button(AboutCarWords.choosePhoto) { choosing = true }
            if model != nil {
                Button(Words.car3dPaintChange, action: onPaint)
            }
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
