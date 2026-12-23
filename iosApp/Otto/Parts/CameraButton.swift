import SwiftUI

struct CameraButton: View {
    let text: String
    var enabled = true
    let onShot: (PhotoPick) -> Void
    let onRefused: () -> Void
    @State private var shooting = false

    var body: some View {
        TonalButton(text: text, enabled: enabled, action: openCamera)
            .fullScreenCover(isPresented: $shooting) {
                CameraPicker(
                    onShot: { image in
                        shooting = false
                        onShot(.camera(image))
                    },
                    onCancel: { shooting = false }
                )
                .ignoresSafeArea()
            }
    }

    private func openCamera() {
        CameraAccess.open({ shooting = true }, refused: onRefused)
    }
}
