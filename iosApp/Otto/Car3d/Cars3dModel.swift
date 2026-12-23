import Combine
import Foundation
import OttoShared

final class Cars3dModel: ObservableObject {
    @Published private var shown: [String: Car3dShown] = [:]

    private let cars: PhoneCar3d
    private var watches: [String: CallWatch] = [:]
    private var models: [String: Car3dModelView] = [:]
    private var editions = 0

    init(phone: OttoPhone) {
        cars = phone.car3d
    }

    deinit {
        watches.values.forEach { $0.stop() }
    }

    func car(_ id: String) -> Car3dShown {
        shown[id] ?? .waiting
    }

    func show(_ id: String) {
        guard watches[id] == nil else { return }
        watches[id] = cars.watch(car: id) { [weak self] in self?.take($0, of: id) }
    }

    func build(_ id: String) {
        cars.build(car: id)
    }

    func history(_ id: String, spot: String) -> SpotHistory? {
        cars.history(car: id, spot: spot).map(SpotHistory.init(view:))
    }

    private func take(_ view: Car3dView, of id: String) {
        shown[id] = Car3dShown(
            loading: view.loading,
            damaged: view.damaged,
            files: view.model.map { files($0, of: id) },
            due: view.model?.due ?? [],
            build: view.build.map(Car3dShown.Build.init(view:))
        )
        models[id] = view.model
    }

    private func files(_ model: Car3dModelView, of id: String) -> Car3dFiles {
        if let known = models[id], known.hasSameFiles(other: model), let files = shown[id]?.files {
            return files
        }
        editions += 1
        return Car3dFiles(json: URL(fileURLWithPath: model.json), bin: URL(fileURLWithPath: model.bin), edition: editions)
    }
}
