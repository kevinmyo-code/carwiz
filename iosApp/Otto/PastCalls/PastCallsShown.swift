import Foundation
import OttoShared

struct PastCallsShown {
    enum Calls {
        case loading
        case unreadable
        case kept([Call])
    }

    struct Call: Identifiable {
        let id: String
        let started: String
        let car: String?
        let length: String
        let gist: String?
        let lines: [Line]
        let source: PastCallView?

        var line: String {
            [started, carAndLength].joined(separator: PastCallsShown.apart)
        }

        var carAndLength: String {
            [car, length].compactMap { $0 }.joined(separator: PastCallsShown.apart)
        }

        var title: String {
            car.map { "Call about \($0)" } ?? "Call with Otto"
        }

        var timeLine: String {
            [started, length].joined(separator: PastCallsShown.apart)
        }
    }

    struct Line: Identifiable {
        let id: Int
        let fromUser: Bool
        let label: String
        let text: String
    }

    struct Toast {
        let id: Int64
        let text: String
        let shownFor: Double
        let source: PastCallsToastView?
    }

    let calls: Calls
    let toast: Toast?

    static let loading = PastCallsShown(calls: .loading, toast: nil)
    static let apart = " · "

    func found(_ id: String) -> Call? {
        guard case let .kept(kept) = calls else { return nil }
        return kept.first { $0.id == id }
    }

    var lastLine: String? {
        switch calls {
        case .loading:
            return nil
        case .unreadable:
            return "Otto could not read your past calls."
        case let .kept(kept):
            return kept.first?.line ?? "No calls yet."
        }
    }
}

extension PastCallsShown {
    init(page: PastCallsPageView) {
        calls = PastCallsShown.calls(page.calls)
        toast = page.toast.map { Toast(id: $0.id, text: PastCallsShown.words($0.notice), shownFor: $0.shownForSeconds, source: $0) }
    }

    private static func calls(_ calls: PastCallsListView) -> Calls {
        if calls is PastCallsUnreadableView {
            return .unreadable
        }
        guard let kept = calls as? PastCallsKeptView else { return .loading }
        return .kept(kept.calls.map(call))
    }

    private static func call(_ call: PastCallView) -> Call {
        Call(
            id: call.key,
            started: callStart(call.startedSeconds),
            car: call.car,
            length: length(call.lengthCount, inMinutes: call.lengthInMinutes),
            gist: call.gist,
            lines: call.lines.enumerated().map { line($0.offset, $0.element) },
            source: call
        )
    }

    private static func line(_ index: Int, _ line: PastLineView) -> Line {
        Line(
            id: index,
            fromUser: line.fromUser,
            label: [line.fromUser ? "You" : "Otto", line.clock].joined(separator: apart),
            text: line.photo ? "Photo sent to Otto" : line.text
        )
    }

    private static func length(_ count: Int64, inMinutes: Bool) -> String {
        inMinutes ? "\(count) min" : "\(count) s"
    }

    private static func words(_ notice: PastCallsNoticeView) -> String {
        switch notice {
        case is CallSavedNoticeView:
            return "Call saved to Past calls"
        case is CallNotSavedNoticeView:
            return "Otto could not save this call"
        case is CallNotDeletedNoticeView:
            return "Otto could not delete this call"
        case is CallsNotDeletedNoticeView:
            return "Otto could not delete your calls"
        case is CallNotesNotClearedNoticeView:
            return "Otto deleted the call but couldn't clear its notes."
        case is CallsNotesNotClearedNoticeView:
            return "Otto deleted your calls but couldn't clear their notes."
        default:
            assertionFailure("no words for the past calls notice \(notice)")
            return "Otto could not delete your calls"
        }
    }
}

extension PastCallsShown {
    static let screenshots: [String: PastCallsShown] = [
        "past-calls": PastCallsShown(calls: .kept(fixedCalls), toast: nil),
    ]

    static let fixedCall = Call(
        id: "c1",
        started: callStart(1_796_893_200),
        car: nil,
        length: length(4, inMinutes: true),
        gist: "The engine light came on.",
        lines: [
            Line(id: 0, fromUser: false, label: "Otto · 0:00", text: "Otto here."),
            Line(id: 1, fromUser: true, label: "You · 0:03", text: "The engine light came on."),
            Line(id: 2, fromUser: true, label: "You · 0:41", text: "Photo sent to Otto"),
            Line(id: 3, fromUser: false, label: "Otto · 1:12", text: "An amber light that stays on is not an emergency. Book a check this week."),
        ],
        source: nil
    )

    private static let fixedCalls = [
        fixedCall,
        Call(id: "c2", started: callStart(1_796_720_400), car: nil, length: length(52, inMinutes: false), gist: "Is it safe to drive with the tire light on?", lines: [], source: nil),
        Call(id: "c3", started: callStart(1_796_288_400), car: nil, length: length(9, inMinutes: true), gist: "The car shakes above 60 on the highway, mostly when the road is wet and I brake.", lines: [], source: nil),
    ]
}
