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
    let directVoice: Bool?
    let onDirectVoice: (Bool) -> Void
    let directBrain: DirectBrain
    let onDirectBrain: (DirectBrain) -> Void
    let onOpenMemory: () -> Void
    let deleteUploads: DeleteUploads
    let onAskDeleteUploads: () -> Void
    let onDeleteUploads: () -> Void
    let onCloseDeleteUploads: () -> Void
    let onBack: () -> Void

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
                            help: "Let Otto learn from your call transcripts. Otto keeps no audio.",
                            on: helpImprove,
                            onChange: onHelpImprove
                        )
                        if let directVoice {
                            RowRule()
                            SwitchRow(
                                title: "Test voice: Cartesia from this phone",
                                help: "Otto hears and speaks through Cartesia and thinks with the brain you pick, all called from this phone. A test for faster replies. Starts with your next call.",
                                on: directVoice,
                                onChange: onDirectVoice
                            )
                            if directVoice {
                                ForEach(BrainOption.all) { option in
                                    OptionRow(title: option.name, line: option.about, on: option.brain == directBrain, ruled: true) { onDirectBrain(option.brain) }
                                }
                            }
                        }
                    }
                    Block(head: "Your data", spacing: 0) {
                        SwitchRow(
                            title: "Remember between calls",
                            help: "Otto keeps short notes from your calls on this phone and uses them in your next calls.",
                            on: remembers,
                            onChange: onRemembers
                        )
                        MemoryOpenRow(onOpen: onOpenMemory)
                        RowRule()
                        DeleteChoice(
                            about: "Deletes the call transcripts this phone sent to Otto's server to help improve Otto. Past calls on this phone stay.",
                            action: "Delete my uploaded transcripts",
                            onAsk: onAskDeleteUploads
                        )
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

private struct MemoryOpenRow: View {
    let onOpen: () -> Void

    var body: some View {
        ListRow(ruled: true, action: onOpen) {
            OttoText("What Otto remembers", .heading)
                .frame(maxWidth: .infinity, alignment: .leading)
            Punched(icon: .next, size: OttoSize.chevron)
                .foregroundStyle(OttoColors.muted)
        }
    }
}

private struct BrainOption: Identifiable {
    let brain: DirectBrain
    let name: String
    let about: String

    var id: String { brain.saved }

    static let all = [
        BrainOption(brain: DirectBrain.gemmaonbedrock, name: "Gemma on Bedrock", about: "Gemma 4 31B on Amazon Bedrock"),
        BrainOption(brain: DirectBrain.geminionvertex, name: "Gemini on Vertex", about: "Gemini 3.5 Flash Lite on Google Vertex AI"),
    ]
}
