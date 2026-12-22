import SwiftUI

struct GiveActions {
    let onLook: () -> Void
    let onMake: () -> Void
    let onCancel: () -> Void
    let onDelete: (() -> Void)?
}

struct GiveCarScreen: View {
    let car: GarageShown.Car
    let giving: Giving
    let synced: Bool
    let actions: GiveActions
    let onBack: () -> Void
    @State private var deleting = false
    @State private var message: SharedText?

    var body: some View {
        ZStack(alignment: .bottom) {
            VStack(spacing: 0) {
                TopBar(onBack: onBack) {
                    Spacer(minLength: 0)
                }
                ScreenTitle(Words.giveCar, line: car.name)
                ScrollView {
                    VStack(alignment: .leading, spacing: OttoSpace.apart) {
                        standing
                        if giving.state != .received {
                            WhatMoves()
                        } else if actions.onDelete == nil {
                            Muted(text: Words.garageLockedInCall)
                                .padding(.horizontal, OttoSpace.row)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.horizontal, OttoSpace.edge)
                    .padding(.bottom, OttoSpace.section)
                }
                Foot {
                    if let failed = giving.failed {
                        Plain(text: failed.words)
                    }
                    buttons
                }
            }
            if deleting, let delete = actions.onDelete {
                ConfirmSheet(
                    title: Words.deleteCarTitle(car.name),
                    message: Words.deleteCarBody,
                    secondMessage: synced ? Words.deleteOnAllPhones : nil,
                    action: Words.delete,
                    onConfirm: {
                        deleting = false
                        delete()
                    },
                    onDismiss: { deleting = false }
                )
            }
        }
        .background(OttoColors.page.ignoresSafeArea())
        .sheet(item: $message) { text in
            ShareSheet(text: text)
                .presentationDetents([.medium, .large])
        }
        .onAppear(perform: actions.onLook)
    }

    @ViewBuilder private var standing: some View {
        switch giving.state {
        case let .waiting(_, until):
            StandingBlock(head: Words.giveWaiting, line: Words.giveUntil(ShareScanWords.moment(until)))
        case .taken:
            StandingBlock(head: Words.giveTaken, line: Words.giveTakenLine)
        case .received:
            StandingBlock(head: Words.giveReceived, line: Words.giveReceivedLine)
        case .notSent, nil:
            Muted(text: Words.giveIntro)
                .padding(.horizontal, OttoSpace.row)
        }
    }

    @ViewBuilder private var buttons: some View {
        switch giving.state {
        case let .waiting(address, _):
            SolidButton(text: Words.giveSend, enabled: !giving.busy) {
                message = SharedText(text: Words.giveMessage(ShareHistoryWords.model(car), address))
            }
            TonalButton(text: Words.giveCancel, enabled: !giving.busy, action: actions.onCancel)
        case .taken:
            SolidButton(text: Words.giveCheck, enabled: !giving.busy, action: actions.onLook)
        case .received:
            SolidButton(text: Words.giveDelete, enabled: actions.onDelete != nil) { deleting = true }
        case .notSent:
            SolidButton(text: giving.busy ? Words.giveBusy : Words.giveMake, enabled: !giving.busy, action: actions.onMake)
        case nil:
            SolidButton(text: giving.busy ? Words.giveBusy : Words.takeTryAgain, enabled: !giving.busy, action: actions.onLook)
        }
    }
}

private struct StandingBlock: View {
    let head: String
    let line: String

    var body: some View {
        Block {
            OttoText(head, .heading)
                .fixedSize(horizontal: false, vertical: true)
            Muted(text: line)
        }
    }
}

private struct WhatMoves: View {
    var body: some View {
        Block(head: Words.giveMoves) {
            Plain(text: Words.giveMovesCar)
            Plain(text: Words.giveMovesScans)
            Plain(text: Words.giveMovesWork)
        }
        Block(head: Words.giveStays) {
            Plain(text: Words.giveStaysYou)
            Plain(text: Words.giveStaysDetails)
            Plain(text: Words.giveStaysOtto)
        }
        Muted(text: Words.giveCare)
            .padding(.horizontal, OttoSpace.row)
        Muted(text: Words.giveServer)
            .padding(.horizontal, OttoSpace.row)
    }
}

private extension Giving.Failure {
    var words: String {
        switch self {
        case .tooMany: Words.giveTooMany
        case .noAnswer: Words.giveNoAnswer
        }
    }
}
