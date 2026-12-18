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
                TopBar(onBack: onBack) {
                    Spacer(minLength: 0)
                }
                ScreenTitle("What Otto remembers")
                ScrollView {
                    VStack(alignment: .leading, spacing: OttoSpace.apart) {
                        if !shown.remembers {
                            Note(text: "Remember between calls is off.", line: "Otto learns nothing new from your calls and uses none of these notes. Turn it on in Settings.")
                        }
                        if shown.failed {
                            OttoText(MemoryScreen.notChanged, .strong)
                                .fixedSize(horizontal: false, vertical: true)
                                .padding(.horizontal, OttoSpace.section - OttoSpace.edge)
                                .padding(.vertical, OttoSpace.row)
                                .onAppear { AccessibilityNotification.Announcement(MemoryScreen.notChanged).post() }
                        }
                        shelf
                    }
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.top, OttoSpace.near)
                    .padding(.bottom, OttoSpace.section)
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
            Note(text: "Otto could not read the notes from your calls.", line: nil)
            forgetEverythingButton
        case let .kept(kept):
            if kept.empty {
                Note(text: "Nothing yet.", line: "After a call, Otto keeps short notes about you and your car here.")
            } else {
                keptList(kept)
                forgetEverythingButton
            }
        }
    }

    @ViewBuilder
    private func keptList(_ kept: MemoryShown.Kept) -> some View {
        if !kept.profile.isEmpty {
            group("Your profile", kept.profile)
        }
        if !kept.aboutYou.isEmpty {
            group("About you", kept.aboutYou)
        }
        ForEach(kept.cars) { car in
            group(car.name ?? "A car no longer in your garage", car.rows)
        }
        if !kept.notes.isEmpty {
            group("Call notes", kept.notes)
        }
        if !kept.unread.isEmpty {
            Block(head: "Notes not taken") {
                ForEach(kept.unread) { unread in
                    OttoText(unread.words, .lead)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
        }
    }

    private func group(_ head: String, _ rows: [MemoryShown.Row]) -> some View {
        Block(head: head, spacing: 0) {
            ForEach(Array(rows.enumerated()), id: \.element.id) { index, row in
                MemoryRow(row: row, ruled: index > 0, onForget: { onForget(row) })
            }
        }
    }

    private var forgetEverythingButton: some View {
        TextButton(text: "Forget everything") { asking = true }
    }
}
