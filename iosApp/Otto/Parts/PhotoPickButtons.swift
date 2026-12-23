import PhotosUI
import SwiftUI

struct PhotoPickButtons: View {
    let take: String
    let choose: String
    let onPick: (PhotoPick) -> Void
    let onRefused: () -> Void
    @State private var chosen: PhotosPickerItem?

    var body: some View {
        VStack(spacing: OttoSpace.near) {
            CameraOnly {
                CameraButton(text: take, onShot: onPick, onRefused: onRefused)
            }
            PhotosPicker(selection: $chosen, matching: .images) {
                TonalLabel(text: choose)
            }
            .buttonStyle(.plain)
        }
        .onChange(of: chosen) { _, item in
            guard let item else { return }
            chosen = nil
            onPick(.library(item))
        }
    }
}
