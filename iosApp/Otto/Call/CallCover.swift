enum CallCover {
    case none
    case growing
    case full
    case folding

    init(open: Bool, settledOpen: Bool) {
        switch (open, settledOpen) {
        case (false, false): self = .none
        case (true, false): self = .growing
        case (true, true): self = .full
        case (false, true): self = .folding
        }
    }
}
