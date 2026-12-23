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
    @State private var shooting = false
    @State private var choosing = false
    @State private var chosen: PhotosPickerItem?
    @State private var stopped: Car3dFiles?

    var body: some View {
        VStack(spacing: 0) {
            ZStack(alignment: .bottomTrailing) {
                if photo == nil, in3d?.shown.files == nil {
                    noPicture
                } else {
                    picture
                    photoMenu(removes: photo != nil) { ChangePhotoFace() }
                        .accessibilityLabel(photo == nil ? Words.carPhotoAdd : Words.carPhotoChange)
                        .padding(OttoSpace.row)
                }
            }
            if let in3d, let line = lineUnder(in3d.shown) {
                TextButton(text: line, action: in3d.onOpen)
            }
        }
        .onAppear { in3d?.onShow() }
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

    private var picture: some View {
        ZStack {
            if let photo {
                CarPicture(car: car, photo: photo)
            } else {
                Punched(icon: .car, size: OttoSize.carOutline)
                    .foregroundStyle(OttoColors.muted)
                    .frame(maxWidth: .infinity, minHeight: OttoSize.carStage)
                    .background(OttoColors.sunk)
            }
            if let in3d, let files = in3d.shown.files {
                CarTurntable(car: car, files: files, due: in3d.shown.due, onOpen: in3d.onOpen, onStop: { stopped = files })
                    .frame(height: OttoSize.carStage)
                    .id(files)
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: OttoRadius.block))
    }

    private func lineUnder(_ shown: Car3dShown) -> String? {
        if let build = shown.build {
            return Car3dWords.title(build)
        }
        if let files = shown.files {
            return files == stopped ? Words.car3dOpen : nil
        }
        guard !shown.loading else { return nil }
        return photo == nil ? Words.car3dInstead : Words.car3dFromPhoto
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
