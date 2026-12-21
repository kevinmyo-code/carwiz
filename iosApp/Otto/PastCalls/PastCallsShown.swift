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
            car.map { Words.transcriptTitle($0) } ?? Words.transcriptTitleNoCar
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

    struct RateAsk {
        enum Question {
            case howItWent
            case whatWentWrong
        }

        let question: Question
        let source: RateAskView?
    }

    let calls: Calls
    let toast: Toast?
    var rateAsk: RateAsk? = nil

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
            return Words.pastCallsUnreadable
        case let .kept(kept):
            return kept.first?.line ?? Words.pastCallsNone
        }
    }
}

extension PastCallsShown {
    init(page: PastCallsPageView) {
        calls = PastCallsShown.calls(page.calls)
        toast = page.toast.map { Toast(id: $0.id, text: PastCallsShown.words($0.notice), shownFor: $0.shownForSeconds, source: $0) }
        rateAsk = page.rateAsk.map { RateAsk(question: $0.asksWhy ? .whatWentWrong : .howItWent, source: $0) }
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
            label: [line.fromUser ? Words.callYou : Words.callTitle, line.clock].joined(separator: apart),
            text: line.photo ? CallWords.photoSent : line.text
        )
    }

    private static func length(_ count: Int64, inMinutes: Bool) -> String {
        inMinutes ? Words.callLengthMinutes(count) : Words.callLengthSeconds(count)
    }

    private static func words(_ notice: PastCallsNoticeView) -> String {
        switch notice {
        case is CallSavedNoticeView:
            return Words.callSaved
        case is CallNotSavedNoticeView:
            return Words.callNotSaved
        case is CallNotDeletedNoticeView:
            return Words.callNotDeleted
        case is CallsNotDeletedNoticeView:
            return Words.callsNotDeleted
        case is CallNotesNotClearedNoticeView:
            return Words.callNotesNotCleared
        case is CallsNotesNotClearedNoticeView:
            return Words.callsNotesNotCleared
        case is RatingNotSavedNoticeView:
            return Words.ratingNotSaved
        default:
            assertionFailure("no words for the past calls notice \(notice)")
            return Words.callsNotDeleted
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
            Line(id: 2, fromUser: true, label: "You · 0:41", text: Words.callPhotoSent),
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
