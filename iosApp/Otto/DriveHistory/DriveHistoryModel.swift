import Combine
import Foundation
import OttoShared

final class DriveHistoryModel: ObservableObject {
    @Published private(set) var shown = DriveHistoryShown.loading
    @Published private(set) var trend: CodeFrame.Trend?

    private let phone: OttoPhone
    private var open: OpenDriveHistory?
    private var trendLoad: CallWatch?

    init(phone: OttoPhone) {
        self.phone = phone
    }

    func show(_ car: GarageShown.Car) {
        guard open == nil, let source = car.source else { return }
        open = phone.openDriveHistory(car: source) { [weak self] page in
            self?.shown = DriveHistoryShown(page: page)
        }
    }

    func leave() {
        open?.close()
        open = nil
        shown = .loading
    }

    func showTrend(_ car: GarageShown.Car, code: String) {
        guard trendLoad == nil, let source = car.source else { return }
        trendLoad = phone.frameTrend(car: source, code: code) { [weak self] view in
            self?.trend = CodeFrame.Trend(view: view)
        }
    }

    func leaveTrend() {
        trendLoad?.stop()
        trendLoad = nil
        trend = nil
    }

    func pick(_ reading: DriveHistoryShown.Reading) {
        guard let source = reading.source else { return }
        open?.pickReading(chip: source)
    }

    func pick(_ day: DriveHistoryShown.CalendarDay) {
        guard let source = day.source else { return }
        open?.pickDay(day: source)
    }

    func calendar(_ month: DateComponents) -> DriveHistoryShown.CalendarMonth? {
        guard let year = month.year, let number = month.month else { return nil }
        let firstWeekday = Int32(Calendar.current.firstWeekday)
        return open?.calendar(year: Int32(year), month: Int32(number), firstWeekday: firstWeekday).map(DriveHistoryShown.CalendarMonth.init(view:))
    }
}
