import SwiftUI

struct BluetoothNotice: View {
    let onOpenSettings: () -> Void

    var body: some View {
        Banner(title: Words.problemNotAllowed, line: GarageWords.bluetoothHowToAllow) {
            TonalButton(text: Words.appSettings, wide: false, action: onOpenSettings)
        }
    }
}
