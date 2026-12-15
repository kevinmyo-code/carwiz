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

    let word: String
    let motion: MeterMotion
    let over: Bool
    let lines: [Line]
    let mode: CallMode
    let muted: Bool
    let voiceMode: CallMode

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
            Line(id: index, fromOtto: line.fromOtto, text: line.photo ? "Photo sent to Otto" : line.text)
        }
    }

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

    static let ringing = CallShown(word: "Ringing", motion: .ringing, over: false, lines: [], mode: .speaker, muted: false, voiceMode: .speaker)

    static let screenshot = CallShown(
        word: "Talking",
        motion: .talking,
        over: false,
        lines: [
            Line(id: 0, fromOtto: true, text: "Otto here."),
            Line(id: 1, fromOtto: false, text: "The engine light came on."),
            Line(id: 2, fromOtto: true, text: "Let me read the codes."),
        ],
        mode: .speaker,
        muted: false,
        voiceMode: .speaker
    )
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
