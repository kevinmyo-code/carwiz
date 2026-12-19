import OttoShared
import SwiftUI

struct SettingsScreen: View {
    let appearance: Appearance
    let onChoose: (Appearance) -> Void
    let lastCall: String?
    let onPastCalls: () -> Void
    let helpImprove: Bool
    let onHelpImprove: (Bool) -> Void
    let remembers: Bool
    let onRemembers: (Bool) -> Void
    let onOpenMemory: () -> Void
    let deleteUploads: DeleteUploads
    let onAskDeleteUploads: () -> Void
    let onDeleteUploads: () -> Void
    let onCloseDeleteUploads: () -> Void
    let onNotices: () -> Void
    let onBack: () -> Void
    @Environment(\.openURL) private var openURL

    var body: some View {
        ZStack(alignment: .bottom) {
            page
            DeleteUploadsSheet(state: deleteUploads, onDelete: onDeleteUploads, onClose: onCloseDeleteUploads)
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    private var page: some View {
        VStack(spacing: 0) {
            TopBar(onBack: onBack) {
                Spacer(minLength: 0)
            }
            ScreenTitle("Settings")
            ScrollView {
                VStack(spacing: OttoSpace.apart) {
                    Block {
                        PastCallsRow(last: lastCall, onOpen: onPastCalls)
                    }
                    Block(head: "Appearance", spacing: 0) {
                        ForEach(Array(Appearance.allCases.enumerated()), id: \.element.id) { index, option in
                            OptionRow(title: option.name, line: option.about, on: option == appearance, ruled: index > 0) { onChoose(option) }
                        }
                    }
                    Block(head: "Calls", spacing: 0) {
                        SwitchRow(
                            title: "Help improve Otto",
                            help: "Your call transcripts, with your car and what Otto read from it, and whether the fixes you log worked, help test and improve Otto. Otto keeps no audio.",
                            on: helpImprove,
                            onChange: onHelpImprove
                        )
                    }
                    Block(head: "Your data", spacing: 0) {
                        SwitchRow(
                            title: "Remember between calls",
                            help: "Otto keeps short notes from your calls on this phone and uses them in your next calls.",
                            on: remembers,
                            onChange: onRemembers
                        )
                        OpenRow(title: "What Otto remembers", ruled: true, onOpen: onOpenMemory)
                        RowRule()
                        DeleteChoice(
                            about: "Deletes the call transcripts this phone sent to Otto's server to help improve Otto. Past calls on this phone stay.",
                            action: "Delete my uploaded transcripts",
                            onAsk: onAskDeleteUploads
                        )
                    }
                    Block(head: "About", spacing: 0) {
                        OpenRow(title: "Privacy policy", ruled: true) { openPrivacyPolicy(openURL) }
                        RowRule()
                        OpenRow(title: "Open source notices", onOpen: onNotices)
                    }
                }
                .padding(.horizontal, OttoSpace.edge)
                .padding(.top, OttoSpace.near)
                .padding(.bottom, OttoSpace.section)
            }
        }
    }
}

private struct DeleteChoice: View {
    let about: String
    let action: String
    let onAsk: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.near) {
            OttoText(about, .small, color: OttoColors.muted)
                .fixedSize(horizontal: false, vertical: true)
            TonalButton(text: action, action: onAsk)
        }
        .padding(.top, OttoSpace.row)
        .padding(.bottom, OttoSpace.gutter)
    }
}

private struct PastCallsRow: View {
    let last: String?
    let onOpen: () -> Void

    var body: some View {
        ListRow(action: onOpen) {
            Punched(icon: .history)
                .foregroundStyle(OttoColors.ink)
            VStack(alignment: .leading, spacing: OttoSpace.lines) {
                OttoText("Past calls", .heading)
                if let last {
                    OttoText(last, .small, color: OttoColors.muted)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            Punched(icon: .next, size: OttoSize.chevron)
                .foregroundStyle(OttoColors.muted)
        }
    }
}

private struct OpenRow: View {
    let title: String
    var ruled = false
    let onOpen: () -> Void

    var body: some View {
        ListRow(ruled: ruled, action: onOpen) {
            OttoText(title, .heading)
                .frame(maxWidth: .infinity, alignment: .leading)
            Punched(icon: .next, size: OttoSize.chevron)
                .foregroundStyle(OttoColors.muted)
        }
    }
}
