import PhotosUI
import SwiftUI

struct PhotoKey: View {
    let onChosen: (@escaping () async throws -> Data) -> Void
    @State private var shooting = false
    @State private var choosing = false
    @State private var picked: PhotosPickerItem?

    var body: some View {
        Menu {
            if UIImagePickerController.isSourceTypeAvailable(.camera) {
                Button(CallWords.takePhoto) { shooting = true }
            }
            Button(CallWords.choosePhoto) { choosing = true }
        } label: {
            CallKeyFace(label: CallWords.photo, icon: .photo)
        }
        .accessibilityLabel(CallWords.photo)
        .photosPicker(isPresented: $choosing, selection: $picked, matching: .images)
        .onChange(of: picked) { _, item in
            guard let item else { return }
            picked = nil
            onChosen { try await PhotoJpeg.of(picked: item) }
        }
        .fullScreenCover(isPresented: $shooting) {
            CameraPicker(
                onShot: { shot in
                    shooting = false
                    onChosen { try await PhotoJpeg.of(shot: shot) }
                },
                onCancel: { shooting = false }
            )
                .ignoresSafeArea()
        }
    }
}
