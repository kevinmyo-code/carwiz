import OttoShared
import SwiftUI

struct NoticesScreen: View {
    let onBack: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            TopBar(onBack: onBack) {
                Spacer(minLength: 0)
            }
            ScreenTitle("Open source notices")
            ScrollView {
                Block(head: "Maker code meanings") {
                    OttoText("The maker code meanings come from dtc-database (github.com/Wal33D/dtc-database), under this license.", .body)
                        .fixedSize(horizontal: false, vertical: true)
                    ForEach(MakerCodeLicenseView.shared.paragraphs, id: \.self) { paragraph in
                        OttoText(paragraph, .small, color: OttoColors.muted)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
                .padding(.horizontal, OttoSpace.edge)
                .padding(.top, OttoSpace.near)
                .padding(.bottom, OttoSpace.section)
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }
}
