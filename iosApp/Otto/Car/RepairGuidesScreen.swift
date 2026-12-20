import SwiftUI

struct RepairGuidesScreen: View {
    let car: GarageShown.Car
    let onOpen: (RepairGuide) -> Void
    let onBack: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            TopBar(onBack: onBack) {
                Spacer(minLength: 0)
            }
            ScreenTitle(RepairGuideWords.title, line: car.name)
            ScrollView {
                VStack(alignment: .leading, spacing: OttoSpace.apart) {
                    OttoText(car.guides.isEmpty ? RepairGuideWords.none : RepairGuideWords.askOtto, .body, color: OttoColors.muted)
                        .fixedSize(horizontal: false, vertical: true)
                        .padding(.horizontal, OttoSpace.row)
                    if !car.guides.isEmpty {
                        Block(spacing: 0) {
                            ForEach(Array(car.guides.enumerated()), id: \.element.id) { at, guide in
                                GuideRow(guide: guide, ruled: at > 0) { onOpen(guide) }
                            }
                        }
                    }
                }
                .padding(.horizontal, OttoSpace.edge)
                .padding(.bottom, OttoSpace.section)
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }
}

private struct GuideRow: View {
    let guide: RepairGuide
    let ruled: Bool
    let onOpen: () -> Void

    var body: some View {
        ListRow(ruled: ruled, action: onOpen) {
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                OttoText(guide.title, .heading)
                OttoText(RepairGuideWords.effort(guide), .small, color: OttoColors.muted)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            Punched(icon: .next, size: OttoSize.chevron)
                .foregroundStyle(OttoColors.muted)
        }
    }
}
