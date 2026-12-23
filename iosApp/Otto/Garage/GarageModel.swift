import Combine
import OttoShared
import UIKit

final class GarageModel: ObservableObject {
    @Published private(set) var shown = GarageShown.loading
    @Published private(set) var added: Int64?
    @Published private(set) var logbookToast: GarageToast?
    @Published private(set) var photoFailed: GarageToast?

    private let garage: PhoneGarage
    private let sharedFiles: SharedFiles
    private let reports: PhoneReports
    private var watch: CallWatch?
    private var adds: Int64 = 0
    private var logs: Int64 = 0
    private var page: GaragePageView?
    private var photoEdits = 0
    private var photoFailures: Int64 = 0

    init(phone: OttoPhone) {
        garage = phone.garage
        sharedFiles = phone.sharedFiles
        reports = phone.reports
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

    func details(of car: GarageShown.Car) -> HandCar {
        car.source.flatMap(garage.detailsForm(car:)).map(HandCar.init(details:)) ?? HandCar()
    }

    func wrongDetails(_ start: HandCar, _ details: HandCar) -> Set<String> {
        Set(garage.wrongDetails(start: start.details, fields: details.details))
    }

    func saveDetails(_ details: HandCar, start: HandCar, for car: GarageShown.Car) {
        guard let source = car.source else { return }
        garage.editDetails(car: source, start: start.details, fields: details.details)
        logbookChanged(Words.detailsSaved)
    }

    func addedShown(_ key: Int64) {
        if added == key {
            added = nil
        }
    }

    func wrongLogbookFields(_ entry: LogbookEntry) -> Set<String> {
        Set(garage.wrongLogbookFields(fields: GarageModel.fields(entry)))
    }

    func log(_ entry: LogbookEntry, for car: GarageShown.Car) {
        guard let source = car.source else { return }
        garage.logService(car: source, fields: GarageModel.fields(entry))
        logbookChanged(Words.logbookSaved)
    }

    func wrongLogbookEdit(_ stored: LoggedService.Stored, start: LogbookEntry, entry: LogbookEntry) -> Set<String> {
        guard let source = stored.source else { return [] }
        return Set(garage.wrongLogbookEdit(entry: source, start: GarageModel.fields(start), fields: GarageModel.fields(entry)))
    }

    func editEntry(_ stored: LoggedService.Stored, for car: GarageShown.Car, start: LogbookEntry, entry: LogbookEntry) -> String? {
        guard let source = car.source, let entrySource = stored.source else { return nil }
        let name = garage.editService(car: source, entry: entrySource, start: GarageModel.fields(start), fields: GarageModel.fields(entry))
        logbookChanged(Words.entrySaved)
        return name
    }

    func deleteEntry(_ stored: LoggedService.Stored, for car: GarageShown.Car) {
        guard let source = car.source, let entrySource = stored.source else { return }
        garage.deleteService(car: source, entry: entrySource)
        logbookChanged(Words.entryDeleted)
    }

    func sharedHistory(_ shows: SharedHistory.Shows, for car: GarageShown.Car) -> SharedHistory {
        guard let source = car.source, let view = garage.sharedHistory(car: source, vin: shows.vin, health: shows.health, details: shows.details) else { return .empty }
        return SharedHistory(view: view)
    }

    var historySharing: HistorySharing {
        HistorySharing(
            pdf: { [self] printed, name in
                try await SealedHistoryPdf(checkPage: reports.checkPage, seal: seal).write(printed, to: pdfFile(name))
            },
            spreadsheet: { [self] rows, name in
                let url = try pdfFile(name)
                try Data(reports.csv(rows: rows).utf8).write(to: url)
                return url
            }
        )
    }

    @MainActor
    private func seal(_ pdf: Data) async -> Data? {
        await withCheckedContinuation { answer in
            reports.seal(pdf: pdf) { answer.resume(returning: $0) }
        }
    }

    func hasGuessToShare(_ car: GarageShown.Car) -> Bool {
        car.source.map { garage.hasGuessToShare(car: $0) } ?? false
    }

    func sharedScan(_ shows: SharedScan.Shows, for car: GarageShown.Car) -> SharedScan? {
        guard let source = car.source else { return nil }
        return garage.sharedScan(car: source, vin: shows.vin, guesses: shows.guess).map(SharedScan.init(view:))
    }

    func pdfFile(_ name: String) throws -> URL {
        URL(fileURLWithPath: try sharedFiles.pdf(name: name))
    }

    var intervalDistances: ClosedRange<Int> {
        Int(garage.intervalDistanceLeast)...Int(garage.intervalDistanceMost)
    }

    func intervalProblems(_ form: IntervalEntry) -> Set<String> {
        Set(garage.intervalProblems(fields: GarageModel.fields(form)))
    }

    func saveIntervals(_ forms: [IntervalEntry], for car: GarageShown.Car) {
        guard let source = car.source else { return }
        garage.saveIntervals(car: source, fields: forms.map { GarageModel.fields($0) })
        logbookChanged(MaintenanceWords.intervalsSaved)
    }

    func odometerCheck(_ typed: String, for car: GarageShown.Car) -> String {
        guard let source = car.source else { return "Wrong" }
        return garage.odometerCheck(car: source, typed: typed)
    }

    func saveOdometer(_ typed: String, for car: GarageShown.Car) {
        guard let source = car.source else { return }
        garage.saveOdometer(car: source, typed: typed)
        logbookChanged(MaintenanceWords.odometerSaved)
    }

    func answerRepair(_ ask: RepairAsk, _ worked: RepairWorked, for car: GarageShown.Car) {
        guard let source = car.source, let tap = ask.source else { return }
        garage.answerRepair(car: source, tap: tap, worked: worked)
        logbookChanged(RepairCardWords.thanks(for: ask, worked))
    }

    func logbookToastShown(_ key: Int64) {
        if logbookToast?.key == key {
            logbookToast = nil
        }
    }

    private func logbookChanged(_ text: String) {
        logs += 1
        logbookToast = GarageToast(key: logs, text: text)
    }

    private static func fields(_ form: IntervalEntry) -> IntervalFields {
        IntervalFields(item: form.item, every: form.every, orEvery: form.orEvery)
    }

    private static func fields(_ entry: LogbookEntry) -> LogbookFields {
        let parts = Calendar.gregorian.dateComponents([.year, .month, .day], from: entry.day)
        guard let year = parts.year, let month = parts.month, let day = parts.day else {
            preconditionFailure("no calendar day for \(entry.day)")
        }
        return LogbookFields(year: Int32(year), month: Int32(month), day: Int32(day), work: workField(entry.work), mileage: entry.mileage, cost: entry.cost, doneBy: entry.doneBy, note: entry.note, fixCode: entry.fixCode, fixKind: entry.fixKind)
    }

    private static func workField(_ work: LogbookEntry.Work) -> LogbookWorkField {
        switch work {
        case let .written(words):
            return WrittenWorkField(words: words)
        case let .listed(item):
            return ListedWorkField(item: item)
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

    func vinCheck(_ typed: String, for car: GarageShown.Car) -> String {
        guard let source = car.source else { return "Empty" }
        return garage.vinCheck(car: source, typed: typed)
    }

    func typeVin(_ typed: String, for car: GarageShown.Car) {
        guard let source = car.source else { return }
        garage.typeVin(car: source, typed: typed)
    }

    func closeBuildOffer(_ car: GarageShown.Car) {
        guard let source = car.source else { return }
        garage.closeBuildOffer(car: source)
    }

    func buildSheetActions(for car: GarageShown.Car, synced: Bool) -> BuildSheetActions {
        BuildSheetActions(
            synced: synced,
            anotherCar: { [garage] sheet in
                guard let source = car.source, let other = garage.anotherCarsSheet(car: source, read: sheet) else { return nil }
                return Words.sheetAnotherCar(other.sheetEnds, other.carEnds)
            },
            onSave: { [garage] sheet in
                guard let source = car.source else { return }
                garage.saveBuildSheet(car: source, read: sheet)
            },
            onRemove: { [garage] in
                guard let source = car.source else { return }
                garage.removeBuildSheet(car: source)
            }
        )
    }

    func selectAnotherCar() {
        garage.selectAnotherCar()
    }

    func delete(_ car: GarageShown.Car) {
        guard let source = car.source else { return }
        garage.delete(car: source) { [weak self] in
            self?.photoNotChanged(AboutCarWords.photoNotRemoved)
        }
    }

    func in3d(_ car: GarageShown.Car) -> CarIn3d? {
        guard let source = car.source, let shown = car.in3d else { return nil }
        return CarIn3d(
            shown: shown,
            history: { [garage] in garage.partHistory(car: source, spot: $0).map(SpotHistory.init(view:)) },
            onPaint: { [garage] in garage.paint(car: source, paint: $0.source) },
            onPhotoInstead: { [garage] in garage.showPhotoInstead(car: source, instead: $0) }
        )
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

    func photoCameraRefused() {
        photoNotChanged(Words.callPhotoCameraRefused)
    }

    func photoFailureShown(_ key: Int64) {
        if photoFailed?.key == key {
            photoFailed = nil
        }
    }

    func notesNoticeGone(_ shown: Int64) {
        garage.notesNoticeGone(shown: shown)
    }

    func notSavedGone(_ shown: Int64) {
        garage.notSavedGone(shown: shown)
    }

    func dismissProblems() {
        garage.dismissProblems()
    }

    func scan(for car: GarageShown.Car?) {
        garage.scan(target: car?.source)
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
        photoFailed = GarageToast(key: photoFailures, text: text)
    }

    private func show() {
        guard let page else { return }
        let edit = photoEdits
        shown = GarageShown(page: page) { [garage] car in
            garage.photo(car: car).map { CarPhoto(path: $0, edit: edit) }
        }
    }

    func openAppSettings() {
        AppSettings.open()
    }
}

struct GarageToast {
    let key: Int64
    let text: String
}
