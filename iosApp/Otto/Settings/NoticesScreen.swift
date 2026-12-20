import OttoShared
import SwiftUI

struct NoticesScreen: View {
    let onBack: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            TopBar(onBack: onBack) {
                Spacer(minLength: 0)
            }
            ScreenTitle(Words.notices)
            ScrollView {
                Block(head: Words.noticesMakerCodes) {
                    OttoText(Words.noticesMakerCodesSource, .body)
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
