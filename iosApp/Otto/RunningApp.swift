import OttoShared
import SwiftUI

struct RunningApp: View {
    @EnvironmentObject private var call: CallModel
    @EnvironmentObject private var garage: GarageModel
    @EnvironmentObject private var pastCalls: PastCallsModel
    @EnvironmentObject private var notifications: NotificationAccess
    @EnvironmentObject private var update: UpdateModel
    @EnvironmentObject private var reportIssue: ReportIssueModel
    @EnvironmentObject private var push: PushModel
    @EnvironmentObject private var handover: HandoverModel
    @Environment(\.openURL) private var openURL
    @Environment(\.moves) private var moves
    @Environment(\.loops) private var loops
    @State private var visit = PageVisit.first
    @State private var settledOpen = false
    @State private var openedByBar = false

    var body: some View {
        ZStack(alignment: .bottom) {
            underCall
        }
        .overlayPreferenceValue(CallSpots.self) { spots in
            CallLayer(spots: spots, cover: cover, openedByBar: openedByBar, onOpened: opened)
        }
        .onChange(of: garage.shown.foundCar, initial: true) { _, found in
            guard let found else { return }
            go(to: .car(found), from: page.screen)
            garage.dismissScan()
        }
        .task(id: call.onCallScreen) {
            if !call.onCallScreen {
                await fold()
            }
        }
        .task { await drive() }
    }

    private var page: PageVisit {
        visit.fallingBack(to: visit.screen.orFallback(garage: garage.shown, pastCalls: pastCalls.shown))
    }

    private var cover: CallCover {
        CallCover(open: call.onCallScreen, settledOpen: settledOpen)
    }

    private func go(to next: AppScreen, from shown: AppScreen) {
        visit.go(to: next, from: shown)
    }

    private var drives: Bool { UserDefaults.standard.bool(forKey: "OttoDrive") }

    @MainActor
    private func drive() async {
        guard drives else { return }
        func wait(_ seconds: Double) async { try? await Task.sleep(for: .seconds(seconds)) }
        if garage.shown.cars.isEmpty {
            _ = garage.addByHand(HandCar(name: "F-150", make: "Ford", model: "F-150", year: "2017"))
        }
        await wait(5)
        for next in [AppScreen.settings, .pastCalls, .settings, .home] {
            go(to: next, from: page.screen)
            await wait(1.2)
        }
        for next in [AppScreen.garage, .home, .settings, .home] {
            go(to: next, from: page.screen)
            await wait(0.12)
        }
        await wait(1.5)
        call.call()
        await wait(0.5)
        call.agreeToAi()
        await wait(3)
        call.leave()
        await wait(1.5)
        returnByBar()
        await wait(1.5)
        call.hangUp()
        await wait(4)
        call.chat()
        await wait(3)
        call.type("Why is my engine light on?")
        await wait(9)
        call.type("Is it safe to drive?")
        await wait(7)
        call.hangUp()
        await wait(4)
        if let car = garage.shown.cars.first {
            go(to: .car(car.id), from: page.screen)
            await wait(1.5)
            call.call()
            await wait(3)
            call.hangUp()
            await wait(4)
            call.call()
            await wait(0.15)
            call.hangUp()
            await wait(2)
        }
    }

    private func opened() {
        guard call.onCallScreen else { return }
        settledOpen = true
        openedByBar = false
        go(to: .home, from: page.screen)
    }

    private func fold() async {
        if moves {
            try? await Task.sleep(for: .seconds(OttoMotion.callClose))
        }
        guard !Task.isCancelled else { return }
        settledOpen = false
        openedByBar = false
    }

    @ViewBuilder
    private var underCall: some View {
        if let ask = update.ask, ask.mustUpdate {
            UpdateScreen(onUpdate: { openStore(ask) })
                .allowsHitTesting(!call.onCallScreen)
                .accessibilityHidden(call.onCallScreen)
        } else {
            pages
                .environment(\.loops, loops && cover != .full)
                .allowsHitTesting(!call.onCallScreen)
                .accessibilityHidden(call.onCallScreen)
                .ignoresSafeArea(.keyboard, edges: cover == .none ? [] : .bottom)
                .onChange(of: push.tappedCar) { _, car in
                    guard let car else { return }
                    go(to: .car(car), from: page.screen)
                    push.tapOpened()
                }
                .onChange(of: garage.added) { _, added in
                    if added != nil, !drives {
                        notifications.ask()
                    }
                }
        }
    }

    private var pages: some View {
        let page = page
        return ZStack(alignment: .bottom) {
            PageStack(page: page, onGo: { go(to: $0, from: page.screen) })
                .modifier(TakeCarCover(handover: handover, distanceSymbol: garage.distanceSymbol, callLive: call.live, onAdded: { go(to: .car($0), from: page.screen) }))
                .safeAreaInset(edge: .top, spacing: 0) {
                    if showsCallBar, let shown = call.shown {
                        CallBar(word: shown.word, startedAt: call.startedAt, onReturn: returnByBar)
                    }
                }
                .modifier(PageModels(onShow: cover == .full ? nil : page))
                .modifier(AnswersVoice(screens: { voiceScreens }))
            if cover != .full {
                sheets
            }
        }
    }

    @ViewBuilder
    private var sheets: some View {
        GarageOverlays(garage: garage, callLive: call.live, onJustCheck: call.justCheck)
        ReportIssueSheet(state: reportIssue.state, actions: reportActions)
        if call.heldStart != nil {
            AiConsentSheet(onAgree: call.agreeToAi, onNotNow: call.notNow)
        }
        if let ask = update.ask {
            UpdateSheet(onUpdate: { openStore(ask) }, onNotNow: update.notNow)
        }
    }

    private var voiceScreens: VoiceScreens {
        VoiceScreens(
            call: call,
            garage: garage,
            hasCamera: CameraPicker.available,
            isCovered: { waitsForTheUser },
            show: showByVoice,
            returnToCall: {
                if !call.onCallScreen {
                    returnByBar()
                }
            }
        )
    }

    private var waitsForTheUser: Bool {
        handover.taking != nil || call.photoAsked != nil || call.heldStart != nil || reportIssue.state != .closed || update.ask != nil
            || !garage.shown.problems.isEmpty || garage.shown.newCar != nil
    }

    private func showByVoice(_ screen: AppScreen) -> Bool {
        guard screen.orFallback(garage: garage.shown, pastCalls: pastCalls.shown).key == screen.key else { return false }
        call.leave()
        go(to: screen, from: page.screen)
        return true
    }

    private var showsCallBar: Bool {
        call.live && !(cover == .growing && call.opensNew)
    }

    private func returnByBar() {
        openedByBar = true
        call.returnToCall()
    }

    private func openStore(_ ask: UpdateAsk) {
        guard let store = URL(string: ask.storeUrl) else { return }
        openURL(store)
    }

    private var reportActions: ReportIssueActions {
        ReportIssueActions(
            onTalk: {
                reportIssue.close()
                call.callAbout(CallAsk.Companion.shared.reportIssue())
            },
            onType: reportIssue.type,
            onEdit: reportIssue.edit,
            onSend: reportIssue.send,
            onClose: reportIssue.close
        )
    }
}
