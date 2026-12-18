import OttoShared
import SwiftUI

struct SettingsScreen: View {
    let appearance: Appearance
    let onChoose: (Appearance) -> Void
    let lastCall: String?
    let onPastCalls: () -> Void
    let remembers: Bool
    let onRemembers: (Bool) -> Void
    let directVoice: Bool?
    let onDirectVoice: (Bool) -> Void
    let directBrain: DirectBrain
    let onDirectBrain: (DirectBrain) -> Void
    let onOpenMemory: () -> Void
    let onBack: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            TopBar(title: "Settings", onBack: onBack)
            ScrollView {
                PastCallsRow(last: lastCall, onOpen: onPastCalls)
                    .padding(.top, OttoSpace.near)
                VStack(spacing: OttoSpace.section) {
                    TitledSection(title: "Appearance") {
                        VStack(spacing: 0) {
                            ForEach(Appearance.allCases) { option in
                                AppearanceRow(option: option, selected: option == appearance, onClick: { onChoose(option) })
                            }
                        }
                    }
                    if let directVoice {
                        TitledSection(title: "Calls") {
                            SwitchRow(
                                title: "Test voice: Cartesia from this phone",
                                help: "Otto hears and speaks through Cartesia and thinks with the brain you pick, all called from this phone. A test for faster replies. Starts with your next call.",
                                on: directVoice,
                                onChange: onDirectVoice
                            )
                            if directVoice {
                                ForEach(BrainOption.all) { option in
                                    ChoiceRow(name: option.name, about: option.about, selected: option.brain == directBrain, onClick: { onDirectBrain(option.brain) })
                                }
                            }
                        }
                    }
                    TitledSection(title: "Your data") {
                        SwitchRow(
                            title: "Remember between calls",
                            help: "Otto keeps short notes from your calls on this phone and uses them in your next calls.",
                            on: remembers,
                            onChange: onRemembers
                        )
                        SecondButton(text: "What Otto remembers", action: onOpenMemory)
                    }
                }
                .padding(.horizontal, OttoSpace.gutter)
                .padding(.top, OttoSpace.section)
                .padding(.bottom, OttoSpace.gutter)
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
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
            Punched(icon: .next)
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

private struct AppearanceRow: View {
    let option: Appearance
    let selected: Bool
    let onClick: () -> Void

    var body: some View {
        ChoiceRow(name: option.name, about: option.about, selected: selected, onClick: onClick)
    }
}

private struct ChoiceRow: View {
    let name: String
    let about: String
    let selected: Bool
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            VStack(spacing: 0) {
                Rectangle().fill(OttoColors.quiet).frame(height: OttoStroke.rule)
                HStack(spacing: OttoSpace.row) {
                    VStack(alignment: .leading, spacing: OttoSpace.lines) {
                        OttoText(name, .heading)
                        OttoText(about, .small, color: OttoColors.muted)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    if selected {
                        Punched(icon: .check)
                            .foregroundStyle(OttoColors.ink)
                    }
                }
                .padding(.vertical, OttoSpace.row)
                .frame(minHeight: OttoSize.switchRow)
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }
}
