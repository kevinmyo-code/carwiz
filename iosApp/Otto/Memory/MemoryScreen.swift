import SwiftUI

struct MemoryScreen: View {
    let shown: MemoryShown
    let onForget: (MemoryShown.Row) -> Void
    let onForgetEverything: () -> Void
    let onUndo: (MemoryShown.Undo) -> Void
    let onUndoGone: (MemoryShown.Undo) -> Void
    let onBack: () -> Void

    @State private var asking = false

    private static let notChanged = "Otto could not change the notes. Try again."

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(title: "What Otto remembers", onBack: onBack)
                ScrollView {
                    LazyVStack(alignment: .leading, spacing: 0) {
                        if !shown.remembers {
                            MemoryNote(text: "Remember between calls is off.", line: "Otto learns nothing new from your calls and uses none of these notes. Turn it on in Settings.")
                        }
                        if shown.failed {
                            OttoText(MemoryScreen.notChanged, .strong)
                                .padding(.horizontal, OttoSpace.gutter)
                                .padding(.vertical, OttoSpace.row)
                                .onAppear { AccessibilityNotification.Announcement(MemoryScreen.notChanged).post() }
                        }
                        shelf
                    }
                }
            }
            if let undo = shown.undo {
                UndoToast(text: "Note forgotten", action: "Undo", key: undo.id, shownFor: undo.shownFor, onUndo: { onUndo(undo) }, onGone: { onUndoGone(undo) })
            }
            if asking {
                ConfirmSheet(
                    title: "Forget everything?",
                    message: "Otto forgets every note on this screen. Your past calls stay, and Otto does not take notes from them again.",
                    action: "Forget",
                    onConfirm: {
                        asking = false
                        onForgetEverything()
                    },
                    onDismiss: { asking = false }
                )
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
    }

    @ViewBuilder
    private var shelf: some View {
        switch shown.shelf {
        case .loading:
            EmptyView()
        case .unreadable:
            MemoryNote(text: "Otto could not read the notes from your calls.", line: nil)
            forgetEverythingButton
        case let .kept(kept):
            if kept.empty {
                MemoryNote(text: "Nothing yet.", line: "After a call, Otto keeps short notes about you and your car here.")
            } else {
                keptList(kept)
                forgetEverythingButton
            }
        }
    }

    @ViewBuilder
    private func keptList(_ kept: MemoryShown.Kept) -> some View {
        if !kept.aboutYou.isEmpty {
            MemoryHeading(text: "About you")
            rows(kept.aboutYou)
        }
        ForEach(kept.cars) { car in
            MemoryHeading(text: "A car no longer in your garage")
            rows(car.rows)
        }
        if !kept.notes.isEmpty {
            MemoryHeading(text: "Call notes")
            rows(kept.notes)
        }
        if !kept.unread.isEmpty {
            MemoryHeading(text: "Notes not taken")
            ForEach(kept.unread) { unread in
                OttoText(unread.words, .lead)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.horizontal, OttoSpace.gutter)
                    .padding(.vertical, OttoSpace.row)
            }
        }
    }

    private func rows(_ rows: [MemoryShown.Row]) -> some View {
        ForEach(rows) { row in
            MemoryRow(row: row, onForget: { onForget(row) })
        }
    }

    private var forgetEverythingButton: some View {
        QuietButton(text: "Forget everything") { asking = true }
            .padding(.horizontal, OttoSpace.gutter - OttoSpace.row)
            .padding(.vertical, OttoSpace.row)
    }
}

private struct MemoryHeading: View {
    let text: String

    var body: some View {
        OttoText(text, .label, color: OttoColors.muted)
            .accessibilityAddTraits(.isHeader)
            .padding(.horizontal, OttoSpace.gutter)
            .padding(.top, OttoSpace.section)
            .padding(.bottom, OttoSpace.near)
    }
}

private struct MemoryNote: View {
    let text: String
    let line: String?

    var body: some View {
        VStack(alignment: .leading, spacing: OttoSpace.tight) {
            OttoText(text, .body)
            if let line {
                OttoText(line, .small, color: OttoColors.muted)
            }
        }
        .fixedSize(horizontal: false, vertical: true)
        .padding(.horizontal, OttoSpace.gutter)
        .padding(.vertical, OttoSpace.row)
    }
}
