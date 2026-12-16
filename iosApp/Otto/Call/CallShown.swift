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
    }

    struct Caption: Equatable {
        let id: Int
        let fromOtto: Bool
        let text: String
        let holds: Double
    }

    let word: String
    let motion: MeterMotion
    let over: Bool
    let lines: [Line]
    let mode: CallMode
    let muted: Bool
    let voiceMode: CallMode
    let deck: ShownDeck
    let caption: Caption?

    var focus: Bool {
        mode.spoken
    }

    var showsMuted: Bool {
        muted && mode.spoken && !over
    }

    var typing: Bool {
        mode == .chatOnly || showsMuted
    }

    var speakerTap: CallMode {
        mode == .speaker ? .earpiece : .speaker
    }

    var chatTap: CallMode {
        mode == .chatOnly ? voiceMode : .chatOnly
    }
}

extension CallShown {
    init(view: CallView) {
        let shownMode = CallShown.mode(view.mode)
        let mutedListening = view.muted && shownMode.spoken && !view.state.over && view.state == CallState.listening
        mode = shownMode
        over = view.state.over
        muted = view.muted
        voiceMode = CallShown.mode(view.voiceMode)
        let look = mutedListening ? ("Muted", MeterMotion.still) : CallShown.look(view.state)
        word = look.0
        motion = look.1
        lines = view.lines.enumerated().map { index, line in
            Line(id: index, fromOtto: line.fromOtto, text: line.photo ? CallShown.photoSent : line.text)
        }
        deck = ShownDeck(view: view.deck)
        caption = view.lines.last.map { line in
            Caption(id: view.lines.count - 1, fromOtto: line.fromOtto, text: line.photo ? CallShown.photoSent : line.newestSentence, holds: line.holdSeconds)
        }
    }

    private static let photoSent = "Photo sent to Otto"

    private static func look(_ state: CallState) -> (String, MeterMotion) {
        switch state {
        case CallState.pickingup: ("Ringing", .ringing)
        case CallState.listening: ("Listening", .listening)
        case CallState.thinking: ("Thinking", .thinking)
        case CallState.speaking: ("Talking", .talking)
        case CallState.dropped: ("Call dropped", .still)
        default: ("Call ended", .still)
        }
    }

    private static func mode(_ mode: AudioMode) -> CallMode {
        switch mode {
        case AudioMode.handset: .earpiece
        case AudioMode.chatonly: .chatOnly
        default: .speaker
        }
    }

    static let ringing = CallShown(word: "Ringing", motion: .ringing, over: false, lines: [], mode: .speaker, muted: false, voiceMode: .speaker, deck: .empty, caption: nil)

    static let screenshots: [String: CallShown] = [
        "call": fixed(ShownDeck(cards: [ShownDeck.coolant, ShownDeck.catalyst], front: 1, shows: 2), saying: "Your car has one code stored, P0420."),
        "gauge": fixed(ShownDeck(cards: [ShownDeck.catalyst, ShownDeck.coolant], front: 1, shows: 2), saying: "Your coolant is at 92 degrees."),
    ]

    private static func fixed(_ deck: ShownDeck, saying words: String) -> CallShown {
        CallShown(
            word: "Talking",
            motion: .talking,
            over: false,
            lines: [],
            mode: .speaker,
            muted: false,
            voiceMode: .speaker,
            deck: deck,
            caption: Caption(id: 0, fromOtto: true, text: words, holds: fixedHold)
        )
    }

    private static let fixedHold: Double = 3600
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
