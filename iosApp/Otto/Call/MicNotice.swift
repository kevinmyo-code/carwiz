import SwiftUI

struct MicNotice: View {
    let access: MicAccess
    let onOpenSettings: () -> Void

    var body: some View {
        Banner(title: CallWords.micOff, line: CallWords.micHowToAllow(access)) {
            if access == .inSettings {
                TonalButton(text: Words.appSettings, wide: false, action: onOpenSettings)
            }
        }
    }
}
