import Combine
import OttoShared
import UIKit

final class GarageModel: ObservableObject {
    @Published private(set) var shown = GarageShown.loading
    @Published private(set) var added: Int64?
    @Published private(set) var logged: Int64?
    @Published private(set) var photoFailed: PhotoFailed?

    private let garage: PhoneGarage
    private var watch: CallWatch?
    private var adds: Int64 = 0
    private var logs: Int64 = 0
    private var page: GaragePageView?
    private var photoEdits = 0
    private var photoFailures: Int64 = 0

    init(phone: OttoPhone) {
        garage = phone.garage
        watch = garage.watch { [weak self] page in
            self?.page = page
            self?.show()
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

    func wrongLogbookFields(_ entry: LogbookEntry) -> Set<String> {
        let day = GarageModel.day(entry.day)
        return Set(garage.wrongLogbookFields(year: day.year, month: day.month, day: day.day, work: entry.work, mileage: entry.mileage))
    }

    func log(_ entry: LogbookEntry, for car: GarageShown.Car) {
        guard let source = car.source else { return }
        let day = GarageModel.day(entry.day)
        garage.logService(car: source, year: day.year, month: day.month, day: day.day, work: entry.work, mileage: entry.mileage)
        logs += 1
        logged = logs
    }

    func loggedShown(_ key: Int64) {
        if logged == key {
            logged = nil
        }
    }

    private static func day(_ date: Date) -> (year: Int32, month: Int32, day: Int32) {
        let parts = Calendar.current.dateComponents([.year, .month, .day], from: date)
        guard let year = parts.year, let month = parts.month, let day = parts.day else {
            preconditionFailure("no calendar day for \(date)")
        }
        return (Int32(year), Int32(month), Int32(day))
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

    func savePhoto(_ pick: PhotoPick, for car: GarageShown.Car) {
        guard let source = car.source else { return }
        let garage = garage
        Task { @MainActor [weak self] in
            let saved = await Task.detached(priority: .userInitiated) { () -> Bool in
                do {
                    let jpeg = try await pick.jpeg()
                    try garage.savePhoto(car: source, jpeg: jpeg)
                    return true
                } catch {
                    return false
                }
            }.value
            if saved {
                self?.photoChanged()
            } else {
                self?.photoNotChanged(AboutCarWords.photoNotSaved)
            }
        }
    }

    func removePhoto(_ car: GarageShown.Car) {
        guard let source = car.source else { return }
        do {
            try garage.removePhoto(car: source)
            photoChanged()
        } catch {
            photoNotChanged(AboutCarWords.photoNotRemoved)
        }
    }

    func photoFailureShown(_ key: Int64) {
        if photoFailed?.key == key {
            photoFailed = nil
        }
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

    func use(_ adapter: GarageShown.Adapter) {
        guard let source = adapter.source else { return }
        garage.use(adapter: source)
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

    private func photoChanged() {
        photoEdits += 1
        show()
    }

    private func photoNotChanged(_ text: String) {
        photoFailures += 1
        photoFailed = PhotoFailed(key: photoFailures, text: text)
    }

    private func show() {
        guard let page else { return }
        let edit = photoEdits
        shown = GarageShown(page: page) { [garage] car in
            garage.photo(car: car).map { CarPhoto(path: $0, edit: edit) }
        }
    }

    func openAppSettings() {
        guard let url = URL(string: UIApplication.openSettingsURLString) else { return }
        UIApplication.shared.open(url)
    }
}

struct PhotoFailed {
    let key: Int64
    let text: String
}
