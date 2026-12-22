import SwiftUI

struct NamedRow: View {
    let name: String
    let line: String
    let ruled: Bool

    var body: some View {
        LogRow(ruled: ruled) {
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                OttoText(name, .heading)
                Muted(text: line)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}
