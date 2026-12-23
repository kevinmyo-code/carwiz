import Foundation
import OttoShared

struct Car3dFiles: Hashable {
    let json: URL
    let bin: URL
    let edition: Int
}

struct Car3dShown {
    enum Build: Equatable {
        case sending(sent: Int, of: Int)
        case building
        case fetching
        case stopped(reason: String, triesAgain: Bool)
    }

    var loading = false
    var damaged = false
    var files: Car3dFiles?
    var due: [String] = []
    var build: Build?

    static let waiting = Car3dShown(loading: true)
}

struct CarIn3d {
    let shown: Car3dShown
    let onShow: () -> Void
    let onOpen: () -> Void
}

struct SpotHistory {
    let due: [DueService]
    let noRecord: [String]
    let done: [LoggedService]
}

extension Car3dShown.Build {
    init(view: CarBuildView) {
        if let sending = view as? SendingPhotosView {
            self = .sending(sent: Int(sending.sent), of: Int(sending.of))
        } else if view is BuildingCarView {
            self = .building
        } else if view is FetchingCarView {
            self = .fetching
        } else if let stopped = view as? BuildStoppedView {
            self = .stopped(reason: stopped.reason, triesAgain: stopped.triesAgain)
        } else {
            preconditionFailure("no case for \(view)")
        }
    }
}

extension SpotHistory {
    init(view: PartHistoryView) {
        self.init(due: view.due.map(DueService.init(view:)), noRecord: view.noRecord, done: LoggedService.all(view.done))
    }
}
