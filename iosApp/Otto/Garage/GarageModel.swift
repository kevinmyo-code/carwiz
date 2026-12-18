import Combine
import OttoShared
import UIKit

final class GarageModel: ObservableObject {
    @Published private(set) var shown = GarageShown.loading
    @Published private(set) var added: Int64?

    private let garage: PhoneGarage
    private var watch: CallWatch?
    private var adds: Int64 = 0

    init(phone: OttoPhone) {
        garage = phone.garage
        watch = garage.watch { [weak self] page in
            self?.shown = GarageShown(page: page)
        }
    }

    var distanceSymbol: String {
        garage.distanceSymbol
    }

    var toastShownFor: Double {
        garage.toastShownForSeconds
    }

    func wrongFields(_ car: HandCar) -> Set<String> {
        Set(garage.wrongFields(name: car.name, vin: car.vin, make: car.make, model: car.model, year: car.year, engine: car.engine, fuel: car.fuel, odometer: car.odometer))
    }

    func addByHand(_ car: HandCar) -> String {
        adds += 1
        added = adds
        return garage.addByHand(name: car.name, vin: car.vin, make: car.make, model: car.model, year: car.year, engine: car.engine, fuel: car.fuel, odometer: car.odometer)
    }

    func addedShown(_ key: Int64) {
        if added == key {
            added = nil
        }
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
