import SwiftUI

struct PhotoKey: View {
    let onAsk: (PhotoSource) -> Void

    var body: some View {
        Menu {
            if CameraPicker.available {
                Button(CallWords.takePhoto) { onAsk(.camera) }
            }
            Button(CallWords.choosePhoto) { onAsk(.library) }
        } label: {
            CallKeyFace(label: CallWords.photo, icon: .photo)
        }
        .accessibilityLabel(CallWords.photo)
    }
}
