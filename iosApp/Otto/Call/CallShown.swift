import OttoShared

enum MeterMotion {
    case ringing
    case talking
    case listening
    case thinking
    case still
}

enum CallMode {
    case speaker
    case earpiece
    case chatOnly
}

struct CallShown {
    struct Line: Identifiable {
        let id: Int
        let fromOtto: Bool
        let text: String
        var photo: Photo? = nil
    }

    let word: String
    let motion: MeterMotion
    let over: Bool
    let lines: [Line]
    let mode: CallMode
    let muted: Bool
    let voiceMode: CallMode
    let deck: ShownDeck
    var chatOpen = false
    var stopped: String? = nil

    var chatShown: Bool {
        chatOpen || mode == .chatOnly
    }

    var focus: Bool {
        !chatShown
    }

    var showsMuted: Bool {
        muted && mode.spoken && !over
    }

    var typing: Bool {
        chatShown || showsMuted
    }

    var speakerTap: CallMode {
        mode == .speaker ? .earpiece : .speaker
    }

    var chatTap: ChatTap {
        mode == .chatOnly ? .voice(voiceMode) : .chat(open: !chatOpen)
    }

    func chatting(_ open: Bool) -> CallShown {
        var shown = self
        shown.chatOpen = open
        return shown
    }
}

enum ChatTap {
    case voice(CallMode)
    case chat(open: Bool)
}

extension CallShown {
    init(view: CallView) {
        let shownMode = CallShown.mode(view.mode)
        let mutedListening = view.muted && shownMode.spoken && !view.state.over && view.state == CallState.listening
        mode = shownMode
        over = view.state.over
        muted = view.muted
        voiceMode = CallShown.mode(view.voiceMode)
        let look = mutedListening ? (Words.callMuted, MeterMotion.still) : CallShown.look(view.state)
        word = look.0
        motion = look.1
        lines = view.lines.enumerated().map { index, line in
            Line(id: index, fromOtto: line.fromOtto, text: line.photo == nil ? line.text : CallWords.photoSent, photo: line.photo)
        }
        deck = ShownDeck(view: view.deck)
        stopped = view.stop.map(CallWords.stopped)
    }

    private static func look(_ state: CallState) -> (String, MeterMotion) {
        switch state {
        case CallState.pickingup: (Words.callRinging, .ringing)
        case CallState.listening: (Words.callListening, .listening)
        case CallState.thinking: (Words.callThinking, .thinking)
        case CallState.speaking: (Words.callTalking, .talking)
        case CallState.dropped: (Words.callDropped, .still)
        default: (Words.callEnded, .still)
        }
    }

    private static func mode(_ mode: AudioMode) -> CallMode {
        switch mode {
        case AudioMode.handset: .earpiece
        case AudioMode.chatonly: .chatOnly
        default: .speaker
        }
    }

    static let ringing = CallShown(word: Words.callRinging, motion: .ringing, over: false, lines: [], mode: .speaker, muted: false, voiceMode: .speaker, deck: .empty)

    static let screenshots: [String: CallShown] = [
        "call": fixed(ShownDeck(cards: [ShownDeck.coolant, ShownDeck.catalyst], front: 1, shows: 2)),
        "gauge": fixed(ShownDeck(cards: [ShownDeck.catalyst, ShownDeck.coolant], front: 1, shows: 2)),
        "chat": chatOnly,
        "voice-chat": voiceChat,
    ]

    private static let chatOnly = CallShown(
        word: Words.callListening,
        motion: .listening,
        over: false,
        lines: [
            Line(id: 0, fromOtto: false, text: "The engine light came on this morning."),
            Line(id: 1, fromOtto: true, text: "Your car has one code, P0420. The catalytic converter is not cleaning the exhaust as well as it should."),
        ],
        mode: .chatOnly,
        muted: false,
        voiceMode: .speaker,
        deck: .empty
    )

    private static let voiceChat = CallShown(
        word: Words.callTalking,
        motion: .talking,
        over: false,
        lines: chatOnly.lines,
        mode: .speaker,
        muted: false,
        voiceMode: .speaker,
        deck: .empty,
        chatOpen: true
    )

    private static func fixed(_ deck: ShownDeck) -> CallShown {
        CallShown(
            word: Words.callTalking,
            motion: .talking,
            over: false,
            lines: [],
            mode: .speaker,
            muted: false,
            voiceMode: .speaker,
            deck: deck
        )
    }
}

extension CallMode {
    var spoken: Bool {
        self != .chatOnly
    }

    var audioMode: AudioMode {
        switch self {
        case .speaker: AudioMode.speaker
        case .earpiece: AudioMode.handset
        case .chatOnly: AudioMode.chatonly
        }
    }
}
