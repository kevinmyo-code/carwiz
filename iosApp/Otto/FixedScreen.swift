import SwiftUI

enum FixedScreen {
    static func named(_ name: String) -> AnyView? {
        if let fixed = GarageShot.all[name] {
            return AnyView(GarageShotView(shot: fixed))
        }
        if let fixed = CheckShots.all[name] {
            return AnyView(HomeScreen(garage: CheckShots.garage, check: fixed, checkActions: .ignored, callLive: false, rateAsk: nil, onRate: { _, _ in }, onBuildOfferClosed: { _ in }, onCall: {}, onPick: { _ in }, onAnotherCar: {}, onGo: { _ in }))
        }
        if let fixed = ScanShots.named(name) ?? HistoryShots.named(name) ?? HandoverShots.named(name) {
            return fixed
        }
        if let fixed = CarEntryShots.named(name) {
            return fixed
        }
        if let fixed = CallShown.screenshots[name] {
            return AnyView(CallScreen(shown: fixed, car: "Daily driver", time: "1:24", demoVoice: false, onLeave: {}, onHangUp: {}, onSwitch: { _ in }, onChat: { _ in }, onMute: { _ in }, onType: { _ in }, onPhoto: { _ in }))
        }
        if name == "call-bar", let home = GarageShot.all["homecar"] {
            return AnyView(GarageShotView(shot: home, callLive: true).safeAreaInset(edge: .top, spacing: 0) { CallBar(word: Words.callListening, time: "1:24", onReturn: {}) })
        }
        if let fixed = LiveShots.all[name] {
            return AnyView(LiveDataScreen(shown: fixed, paused: false, onFocus: { _ in }, onPause: {}, onBack: {}))
        }
        if let fixed = MemoryShown.screenshots[name] {
            return AnyView(MemoryScreen(shown: fixed, synced: false, onForget: { _ in }, onForgetEverything: {}, onUndo: { _ in }, onUndoGone: { _ in }, onBack: {}))
        }
        if let account = AccountShots.all[name == "delete-data" ? "settings" : name] {
            return AnyView(
                SettingsScreen(
                    account: account,
                    accountActions: .ignored,
                    appearance: .light,
                    onChoose: { _ in },
                    lastCall: "Yesterday · Daily driver · 4 min",
                    onPastCalls: {},
                    helpImprove: true,
                    onHelpImprove: { _ in },
                    recallAlerts: true,
                    onRecallAlerts: { _ in },
                    remembers: true,
                    onRemembers: { _ in },
                    onOpenMemory: {},
                    deleteData: name == "delete-data" ? .asking(accountKeepsCopy: true) : .closed,
                    onAskDeleteData: {},
                    onDeleteData: {},
                    onCloseDeleteData: {},
                    deleteUploads: .closed,
                    onAskDeleteUploads: {},
                    onDeleteUploads: {},
                    onCloseDeleteUploads: {},
                    onReportIssue: {},
                    onNotices: {},
                    onBack: {}
                )
            )
        }
        if let fixed = PastCallsShown.screenshots[name] {
            return AnyView(PastCallsScreen(calls: fixed.calls, synced: false, onOpen: { _ in }, onDeleteAll: {}, onBack: {}))
        }
        if let fixed = DriveHistoryShown.screenshots[name] {
            return AnyView(DriveHistoryScreen(shown: fixed, calendar: { _ in DriveHistoryShown.fixedCalendar }, onPickDay: { _ in }, onPickReading: { _ in }, onBack: {}, startsPicking: name == "drive-history-calendar"))
        }
        if let fixed = HealthHistoryShown.screenshots[name] {
            return AnyView(HealthHistoryScreen(car: "Daily driver", shown: fixed, callLive: false, onCall: {}, onShare: {}, onBack: {}))
        }
        if name == "transcript" || name == "delete-call" {
            return AnyView(TranscriptScreen(call: PastCallsShown.fixedCall, callLive: false, synced: true, onCall: {}, onDelete: {}, onBack: {}, startsAsking: name == "delete-call"))
        }
        if name == "update-required" {
            return AnyView(UpdateScreen(onUpdate: {}))
        }
        if name == "update-recommended" {
            return AnyView(ZStack {
                OttoColors.page.ignoresSafeArea()
                UpdateSheet(onUpdate: {}, onNotNow: {})
            })
        }
        return nil
    }
}
