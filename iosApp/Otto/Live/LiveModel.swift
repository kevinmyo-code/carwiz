import Combine
import OttoShared

final class LiveModel: ObservableObject {
    @Published private(set) var shown = LiveShown.starting
    @Published private(set) var paused = false

    private let garage: PhoneGarage
    private var open: OpenLive?
    private var latest: LiveBoardView?
    private var drawn: LiveBoardView?
    private var focus: String?

    init(phone: OttoPhone) {
        garage = phone.garage
    }

    func show() {
        guard open == nil else { return }
        open = garage.openLive { [weak self] board in
            self?.arrived(board)
        }
    }

    func leave() {
        open?.close()
        open = nil
        latest = nil
        drawn = nil
        focus = nil
        paused = false
        shown = .starting
    }

    func choose(_ value: LiveShown.Value) {
        focus = value.id
        redraw()
    }

    func togglePause() {
        paused.toggle()
        if !paused {
            drawn = latest
            redraw()
        }
    }

    private func arrived(_ board: LiveBoardView) {
        latest = board
        guard !paused else { return }
        drawn = board
        redraw()
    }

    private func redraw() {
        guard let drawn else { return }
        shown = LiveShown(board: drawn, focus: focus)
    }
}
