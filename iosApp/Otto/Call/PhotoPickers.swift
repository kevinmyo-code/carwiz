import PhotosUI
import SwiftUI

enum PhotoSource {
    case camera
    case library
}

struct PhotoPickers: ViewModifier {
    @Binding var asked: PhotoSource?
    let onChosen: (@escaping () async throws -> Data) -> Void
    @State private var picked: PhotosPickerItem?

    func body(content: Content) -> some View {
        content
            .photosPicker(isPresented: shows(.library), selection: $picked, matching: .images)
            .onChange(of: picked) { _, item in
                guard let item else { return }
                picked = nil
                onChosen { try await PhotoJpeg.of(picked: item) }
            }
            .fullScreenCover(isPresented: shows(.camera)) {
                CameraPicker(
                    onShot: { shot in
                        asked = nil
                        onChosen { try await PhotoJpeg.of(shot: shot) }
                    },
                    onCancel: { asked = nil }
                )
                    .ignoresSafeArea()
            }
    }

    private func shows(_ source: PhotoSource) -> Binding<Bool> {
        Binding(
            get: { asked == source },
            set: { shown in
                if !shown, asked == source {
                    asked = nil
                }
            }
        )
    }
}
