import SwiftUI

struct CallLayer: View {
    let spots: [CallSpot: Anchor<CGRect>]
    let cover: CallCover
    let openedByBar: Bool
    @EnvironmentObject private var call: CallModel
    @EnvironmentObject private var garage: GarageModel
    @Environment(\.moves) private var moves

    var body: some View {
        GeometryReader { screen in
            let stage = stage(on: screen)
            ZStack {
                if call.onCallScreen {
                    LiveCallScreen(shown: call.shown ?? CallShown.ringing, car: callCar, startedAt: call.startedAt, photoTrouble: call.photoTrouble, mic: call.mic)
                        .transition(.callPage(grows: stage.place != nil, moves: moves))
                }
            }
            .frame(width: screen.size.width, height: screen.size.height)
            .coordinateSpace(.named(CallStage.coordinates))
            .environment(\.callStage, stage)
        }
    }

    private func stage(on screen: GeometryProxy) -> CallStage {
        let edges = screen.safeAreaInsets
        let room = CGRect(
            x: -edges.leading,
            y: -edges.top,
            width: screen.size.width + edges.leading + edges.trailing,
            height: screen.size.height + edges.top + edges.bottom
        )
        return CallStage(room: room, place: place(on: screen, in: room))
    }

    private func place(on screen: GeometryProxy, in room: CGRect) -> CallPlace? {
        guard let spot = candidates.first(where: { spots[$0] != nil }), let bounds = spots[spot].map({ screen[$0] }), bounds.intersects(room) else { return nil }
        return CallPlace(bounds: bounds, corner: spot.corner(of: bounds), dial: spot.dial.flatMap { spots[$0] }.map { screen[$0] })
    }

    private var candidates: [CallSpot] {
        switch cover {
        case .full, .folding: [.block]
        case .none, .growing: openedByBar ? [.bar] : [.block, .pill, .bar]
        }
    }

    private var callCar: String? {
        switch garage.shown.home {
        case let .own(car):
            return car.name
        case .another:
            return GarageWords.anotherCar
        case .none:
            return nil
        }
    }
}
