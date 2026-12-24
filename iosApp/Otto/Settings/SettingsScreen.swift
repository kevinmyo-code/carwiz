import OttoShared
import SwiftUI

struct SettingsScreen: View {
    let account: AccountShown
    let accountActions: AccountActions
    var canSignIn = true
    let appearance: Appearance
    let onChoose: (Appearance) -> Void
    let voice: OttoVoice
    let voices: [OttoVoice]
    let onChooseVoice: (OttoVoice) -> Void
    let lastCall: String?
    let onPastCalls: () -> Void
    let helpImprove: Bool
    let onHelpImprove: (Bool) -> Void
    let recallAlerts: Bool
    let onRecallAlerts: (Bool) -> Void
    let carAlerts: Bool
    let onCarAlerts: (Bool) -> Void
    let remembers: Bool
    let onRemembers: (Bool) -> Void
    let onOpenMemory: () -> Void
    let deleteData: DeleteData
    let onAskDeleteData: () -> Void
    let onDeleteData: () -> Void
    let onCloseDeleteData: () -> Void
    let deleteUploads: DeleteUploads
    let onAskDeleteUploads: () -> Void
    let onDeleteUploads: () -> Void
    let onCloseDeleteUploads: () -> Void
    let onReportIssue: () -> Void
    let onNotices: () -> Void
    let onBack: () -> Void
    @Environment(\.openURL) private var openURL

    var body: some View {
        ZStack(alignment: .bottom) {
            page
            DeleteDataSheet(state: deleteData, onDelete: onDeleteData, onClose: onCloseDeleteData)
            DeleteUploadsSheet(state: deleteUploads, onDelete: onDeleteUploads, onClose: onCloseDeleteUploads)
            DeleteAccountSheet(state: account.deleting, onDelete: accountActions.onDelete, onClose: accountActions.onCloseDelete)
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    private var page: some View {
        VStack(spacing: 0) {
            TopBar(onBack: onBack) {
                Spacer(minLength: 0)
            }
            ScreenTitle(Words.settings)
            ScrollView {
                VStack(spacing: OttoSpace.apart) {
                    if !account.hidden(canSignIn: canSignIn) {
                        AccountBlock(shown: account, actions: accountActions)
                    }
                    Block {
                        PastCallsRow(last: lastCall, onOpen: onPastCalls)
                    }
                    Block(head: Words.appearance, spacing: 0) {
                        ForEach(Array(Appearance.allCases.enumerated()), id: \.element.id) { index, option in
                            OptionRow(title: option.name, line: option.about, on: option == appearance, ruled: index > 0) { onChoose(option) }
                        }
                    }
                    if !voices.isEmpty {
                        Block(head: Words.voice, spacing: 0) {
                            ForEach(Array(voices.enumerated()), id: \.element.key) { index, option in
                                OptionRow(title: option.title, line: option.about, on: option == voice, ruled: index > 0) { onChooseVoice(option) }
                            }
                        }
                    }
                    Block(head: Words.settingsCalls, spacing: 0) {
                        SwitchRow(
                            title: Words.helpImprove,
                            help: Words.helpImproveAbout,
                            on: helpImprove,
                            onChange: onHelpImprove
                        )
                    }
                    Block(head: Words.settingsNotifications, spacing: 0) {
                        SwitchRow(
                            title: Words.recallAlerts,
                            help: Words.recallAlertsAbout,
                            on: recallAlerts,
                            onChange: onRecallAlerts
                        )
                        RowRule()
                        SwitchRow(
                            title: Words.carAlerts,
                            help: Words.carAlertsAbout,
                            on: carAlerts,
                            onChange: onCarAlerts
                        )
                    }
                    Block(head: Words.settingsData, spacing: 0) {
                        SwitchRow(
                            title: Words.rememberCalls,
                            help: Words.rememberCallsAbout,
                            on: remembers,
                            onChange: onRemembers
                        )
                        OpenRow(title: Words.memoryOpen, ruled: true, onOpen: onOpenMemory)
                        RowRule()
                        VStack(alignment: .leading, spacing: OttoSpace.gutter) {
                            DeleteChoice(about: Words.deleteMyDataAbout, action: Words.deleteMyData, onAsk: onAskDeleteData)
                            DeleteChoice(about: Words.deleteUploadsAbout, action: Words.deleteUploads, onAsk: onAskDeleteUploads)
                        }
                        .padding(.top, OttoSpace.row)
                        .padding(.bottom, OttoSpace.gutter)
                    }
                    Block(head: Words.settingsHelp, spacing: 0) {
                        OpenRow(title: Words.reportIssue, onOpen: onReportIssue)
                    }
                    Block(head: Words.settingsAbout, spacing: 0) {
                        OpenRow(title: Words.privacyPolicy, ruled: true) { openPrivacyPolicy(openURL) }
                        RowRule()
                        OpenRow(title: Words.notices, onOpen: onNotices)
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
                OttoText(Words.pastCalls, .heading)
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
