import Combine
import OttoShared
import UIKit

final class GarageModel: ObservableObject {
    @Published private(set) var shown = GarageShown.loading

    private let garage: PhoneGarage
    private var watch: CallWatch?

    init(phone: OttoPhone) {
        garage = phone.garage
        watch = garage.watch { [weak self] page in
            self?.shown = GarageShown(page: page)
        }
    }

    func vinReadable(_ text: String) -> Bool {
        garage.vinReadable(text: text)
    }

    func add(name: String, vin: String) {
        garage.addCar(name: name, vinText: vin)
    }

    func select(_ car: GarageShown.Car) {
        guard let source = car.source else { return }
        garage.select(car: source)
    }

    func rename(_ car: GarageShown.Car, to name: String) {
        guard let source = car.source else { return }
        garage.rename(car: source, name: name)
    }

    func selectAnotherCar() {
        garage.selectAnotherCar()
    }

    func delete(_ car: GarageShown.Car) {
        guard let source = car.source else { return }
        garage.delete(car: source)
    }

    func notesNoticeGone(_ shown: Int64) {
        garage.notesNoticeGone(shown: shown)
    }

    func dismissProblems() {
        garage.dismissProblems()
    }

    func scan() {
        garage.scan()
    }

    func pick(_ adapter: GarageShown.Adapter) {
        guard let source = adapter.source else { return }
        garage.pick(adapter: source)
    }

    func dismissScan() {
        garage.dismissScan()
    }

    func addScanned(name: String) {
        garage.addScannedCar(name: name)
    }

    func claim(_ car: GarageShown.CouldBe) {
        guard let source = car.source else { return }
        garage.claimScannedCar(car: source)
    }

    func disconnect() {
        garage.disconnect()
    }

    func openAppSettings() {
        guard let url = URL(string: UIApplication.openSettingsURLString) else { return }
        UIApplication.shared.open(url)
    }
}
