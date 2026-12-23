import Foundation
import OttoShared

enum CarRecalls {
    case loading
    case detailsNeeded([String])
    case found(Records)
    case notMatched(vehicle: String)
    case unavailable

    struct Records {
        let recalls: [Recall]
        let complaints: Int
        let complaintParts: [ComplaintPart]
        let read: Date
        let stale: Bool
    }

    struct Recall: Identifiable {
        let id: String
        let part: String
        var parkIt = false
        var parkOutside = false
        let defect: String
        let risk: String
        let remedy: String
        var overTheAir = false
        let reported: DateComponents
        var filedUnder: [String] = []
    }

    struct ComplaintPart {
        let part: String
        let complaints: Int
        var crashes = 0
        var fires = 0
        var injuries = 0
        var deaths = 0
    }
}

extension CarRecalls {
    init(view: RecallsView) {
        if let found = view as? RecallsFoundView {
            self = .found(Records(view: found))
        } else if let needed = view as? RecallsDetailsNeededView {
            self = .detailsNeeded(needed.missing)
        } else if let notMatched = view as? RecallsNotMatchedView {
            self = .notMatched(vehicle: notMatched.vehicle)
        } else if view is RecallsUnavailableView {
            self = .unavailable
        } else {
            guard view is RecallsLoadingView else {
                preconditionFailure("no case for \(view)")
            }
            self = .loading
        }
    }
}

private extension CarRecalls.Records {
    init(view: RecallsFoundView) {
        self.init(
            recalls: view.recalls.map(CarRecalls.Recall.init(view:)),
            complaints: Int(view.complaints),
            complaintParts: view.complaintParts.map(CarRecalls.ComplaintPart.init(view:)),
            read: Date(timeIntervalSince1970: view.readSeconds),
            stale: view.stale
        )
    }
}

private extension CarRecalls.Recall {
    init(view: RecallView) {
        self.init(
            id: view.campaign,
            part: view.part,
            parkIt: view.parkIt,
            parkOutside: view.parkOutside,
            defect: view.defect,
            risk: view.risk,
            remedy: view.remedy,
            overTheAir: view.overTheAir,
            reported: DateComponents(year: Int(view.reportedYear), month: Int(view.reportedMonth), day: Int(view.reportedDay)),
            filedUnder: view.filedUnder
        )
    }
}

private extension CarRecalls.ComplaintPart {
    init(view: ComplaintPartView) {
        self.init(
            part: view.part,
            complaints: Int(view.complaints),
            crashes: Int(view.crashes),
            fires: Int(view.fires),
            injuries: Int(view.injuries),
            deaths: Int(view.deaths)
        )
    }
}
