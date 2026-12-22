import SwiftUI

struct CameraButton: View {
    let text: String
    var enabled = true
    let onShot: (PhotoPick) -> Void
    @State private var shooting = false

    var body: some View {
        TonalButton(text: text, enabled: enabled) { shooting = true }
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
}
