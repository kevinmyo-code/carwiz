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
}

extension CallShown {
    init(view: CallView) {
        let look = CallShown.look(view.state)
        word = look.0
        motion = look.1
        over = view.state.over
        lines = view.lines.enumerated().map { index, line in
            Line(id: index, fromOtto: line.fromOtto, text: line.photo ? "Photo sent to Otto" : line.text)
        }
        mode = CallShown.mode(view.mode)
    }

    private static func look(_ state: CallState) -> (String, MeterMotion) {
        switch state {
        case CallState.pickingUp: ("Ringing", .ringing)
        case CallState.listening: ("Listening", .listening)
        case CallState.thinking: ("Thinking", .thinking)
        case CallState.speaking: ("Talking", .talking)
        case CallState.dropped: ("Call dropped", .still)
        default: ("Call ended", .still)
        }
    }

    private static func mode(_ mode: AudioMode) -> CallMode {
        switch mode {
        case AudioMode.earpiece: .earpiece
        case AudioMode.chatOnly: .chatOnly
        default: .speaker
        }
    }

    static let ringing = CallShown(word: "Ringing", motion: .ringing, over: false, lines: [], mode: .speaker)

    static let screenshot = CallShown(
        word: "Talking",
        motion: .talking,
        over: false,
        lines: [
            Line(id: 0, fromOtto: true, text: "Otto here."),
            Line(id: 1, fromOtto: false, text: "The engine light came on."),
            Line(id: 2, fromOtto: true, text: "Let me read the codes."),
        ],
        mode: .speaker
    )
}

extension CallMode {
    var audioMode: AudioMode {
        switch self {
        case .speaker: AudioMode.speaker
        case .earpiece: AudioMode.earpiece
        case .chatOnly: AudioMode.chatOnly
        }
    }
}
