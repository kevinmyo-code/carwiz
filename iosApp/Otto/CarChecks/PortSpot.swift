import OttoShared

enum PortSpot {
    case usual
    case found(vehicle: String, spot: String)
    case notStandard(instead: String)
    case notChecked
}

extension PortSpot {
    init(view: PortView) {
        if let found = view as? PortFoundView {
            self = .found(vehicle: found.vehicle, spot: found.spot)
        } else if let notStandard = view as? PortNotStandardView {
            self = .notStandard(instead: notStandard.instead)
        } else if view is PortNotCheckedView {
            self = .notChecked
        } else {
            guard view is PortUsualSpotView else {
                preconditionFailure("no case for \(view)")
            }
            self = .usual
        }
    }

    var words: String {
        switch self {
        case .usual: Words.portUsual(PortReport.shared.USUAL_SPOT)
        case let .found(vehicle, spot): Words.portFound(vehicle, spot)
        case let .notStandard(instead): Words.portNotStandard(instead)
        case .notChecked: Words.portNotChecked(PortReport.shared.USUAL_SPOT)
        }
    }
}
