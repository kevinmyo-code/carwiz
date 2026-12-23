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
        VStack(spacing: OttoSpace.near) {
            ZStack(alignment: .bottomTrailing) {
                if photo == nil, model == nil {
                    noPicture
                } else {
                    picture
                    photoMenu(removes: model == nil) { ChangePhotoFace() }
                        .accessibilityLabel(photo == nil ? Words.carPhotoAdd : Words.carPhotoChange)
                        .padding(OttoSpace.row)
                }
            }
            if let in3d {
                viewRow(in3d)
            }
            if let model, stopped == model.shown.file {
                TextButton(text: Words.car3dReload) { stopped = nil }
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
        guard let in3d, !in3d.shown.photoInstead else { return nil }
        return in3d
    }

    private enum Showing: CaseIterable {
        case photo
        case model

        var word: String {
            switch self {
            case .photo: Words.carViewPhoto
            case .model: Words.carViewModel
            }
        }
    }

    private func viewRow(_ in3d: CarIn3d) -> some View {
        HStack(spacing: OttoSpace.near) {
            SegmentedChoice(parts: Showing.allCases, picked: in3d.shown.photoInstead ? .photo : .model, word: \.word) { picked in
                if let picked {
                    in3d.onPhotoInstead(picked == .photo)
                }
            }
            if !in3d.shown.photoInstead {
                PaintKey(paint: in3d.shown.paint, onOpen: onPaint)
            }
        }
    }

    private func remove() {
        in3d?.onPhotoInstead(false)
        actions.onRemove()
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
            if UIImagePickerController.isSourceTypeAvailable(.camera) {
                Button(AboutCarWords.takePhoto, action: openCamera)
            }
            Button(AboutCarWords.choosePhoto) { choosing = true }
            if removes {
                Button(AboutCarWords.removePhoto, role: .destructive, action: remove)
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
