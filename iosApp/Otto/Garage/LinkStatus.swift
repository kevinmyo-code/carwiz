import SwiftUI

struct LinkStatus: View {
    let link: GarageShown.Link
    let held: Bool
    let notificationsOff: Bool
    let onDisconnect: () -> Void
    let onOpenAppSettings: () -> Void
    let onOpenAdapter: () -> Void

    var body: some View {
        Block(head: Words.adapter) {
            HeldLink(link: link, held: held, release: Words.disconnect, onRelease: onDisconnect)
            if link.active, notificationsOff {
                Banner(title: Words.notificationsOff, line: GarageWords.notificationsOffLine) {
                    SolidButton(text: Words.appSettings, wide: false, action: onOpenAppSettings)
                }
            }
            ListRow(ruled: true, action: onOpenAdapter) {
                OttoText(GarageWords.adapterChange, .heading)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Punched(icon: .next, size: OttoSize.chevron)
                    .foregroundStyle(OttoColors.muted)
            }
        }
    }
}

struct HeldLink: View {
    let link: GarageShown.Link
    let held: Bool
    let release: String
    let onRelease: () -> Void

    var body: some View {
        HStack(spacing: OttoSpace.row) {
            line
                .frame(maxWidth: .infinity, alignment: .leading)
            if held {
                TonalButton(text: release, wide: false, action: onRelease)
            }
        }
    }

    @ViewBuilder
    private var line: some View {
        if case let .lost(problem) = link.stage {
            Banner(title: GarageWords.link(link), line: GarageWords.problem(problem).what) { EmptyView() }
        } else {
            LinkLine(text: GarageWords.link(link))
        }
    }
}
