import SwiftUI

struct CodesButtons: View {
    var enabled = true
    let onScan: () -> Void
    let onClear: (() -> Void)?

    var body: some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: OttoSpace.apart) { buttons }
            VStack(spacing: OttoSpace.apart) { buttons }
        }
    }

    @ViewBuilder private var buttons: some View {
        ScanButton(text: Words.scanCodes, enabled: enabled, action: onScan)
        if let onClear {
            SolidButton(text: Words.clearCodes, enabled: enabled, action: onClear)
        }
    }
}
