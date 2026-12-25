import OttoShared

struct CallShown {
    struct Line: Identifiable {
        let id: Int
        let fromOtto: Bool
        let text: String
        var photo: Photo? = nil
    }

    let controls: CallControls
    let lines: [Line]
    let deck: ShownDeck
    var stopped: String? = nil
    var broken: CallBreak? = nil
    var bluetoothInSettings = false

    var over: Bool {
        controls.call.over
    }

    var word: String {
        look.0
    }

    var motion: MeterMotion {
        look.1
    }

    var holdHint: String? {
        controls.resumesOnTap ? Words.callHoldTapSpeaker : nil
    }

    func chatting(_ open: Bool) -> CallShown {
        CallShown(controls: controls.chatting(open: open), lines: lines, deck: deck, stopped: stopped, broken: broken, bluetoothInSettings: bluetoothInSettings)
    }

    private var look: (String, MeterMotion) {
        switch controls.face {
        case CallFace.onhold: (Words.callOnHold, .still)
        case CallFace.muted: (Words.callMuted, .still)
        case CallFace.ringing: (Words.callRinging, .ringing)
        case CallFace.listening: (Words.callListening, .listening)
        case CallFace.thinking: (Words.callThinking, .thinking)
        case CallFace.talking: (Words.callTalking, .talking)
        case CallFace.dropped: (Words.callDropped, .still)
        default: (Words.callEnded, .still)
        }
    }
}

extension CallShown {
    init(view: CallView) {
        controls = view.controls
        lines = view.lines.enumerated().map { index, line in
            Line(id: index, fromOtto: line.fromOtto, text: line.photo == nil ? line.text : CallWords.photoSent, photo: line.photo)
        }
        deck = ShownDeck(view: view.deck)
        stopped = view.stop.map(CallWords.stopped)
        broken = view.broken
        bluetoothInSettings = view.bluetoothInSettings
    }

    static let ringing = CallShown(controls: on(CallState.pickingup), lines: [], deck: .empty)

    static let screenshots: [String: CallShown] = [
        "call": fixed(ShownDeck(cards: [ShownDeck.coolant, ShownDeck.catalyst], front: 1, shows: 2)),
        "gauge": fixed(ShownDeck(cards: [ShownDeck.catalyst, ShownDeck.coolant], front: 1, shows: 2)),
        "misfire": fixed(ShownDeck(view: SampleDecks.shared.misfire)),
        "leaks": fixed(ShownDeck(view: SampleDecks.shared.leaks)),
        "card-logbook": fixed(ShownDeck(view: SampleDecks.shared.logbook)),
        "card-upcoming": fixed(ShownDeck(view: SampleDecks.shared.upcoming)),
        "card-upcoming-singapore": fixed(ShownDeck(view: SampleDecks.shared.upcomingInSingapore)),
        "card-facts": fixed(ShownDeck(view: SampleDecks.shared.facts)),
        "card-report": fixed(ShownDeck(view: SampleDecks.shared.report)),
        "pages": fixed(ShownDeck(view: SampleDecks.shared.pages)),
        "chat": chatOnly,
        "voice-chat": voiceChat,
        "on-hold": onHold,
        "call-bluetooth": bluetoothOff,
    ]

    private static let chatOnly = CallShown(
        controls: on(CallState.listening, mode: AudioMode.chatonly),
        lines: [
            Line(id: 0, fromOtto: false, text: "The engine light came on this morning."),
            Line(id: 1, fromOtto: true, text: "Your car has one code, P0420. The catalytic converter is not cleaning the exhaust as well as it should."),
        ],
        deck: .empty
    )

    private static let voiceChat = CallShown(controls: on(CallState.speaking).chatting(open: true), lines: chatOnly.lines, deck: .empty)

    private static let onHold = CallShown(controls: on(CallState.listening, hold: HoldCause.loss), lines: [], deck: .empty)

    private static let bluetoothOff = CallShown(controls: on(CallState.listening), lines: [], deck: .empty, bluetoothInSettings: true)

    private static func fixed(_ deck: ShownDeck) -> CallShown {
        CallShown(controls: on(CallState.speaking), lines: [], deck: deck)
    }

    private static func on(_ call: CallState, mode: AudioMode = AudioMode.speaker, hold: HoldCause? = nil) -> CallControls {
        CallControls(call: call, mode: mode, hold: hold, muted: false, voiceMode: AudioMode.speaker, chatOpen: false)
    }
}
