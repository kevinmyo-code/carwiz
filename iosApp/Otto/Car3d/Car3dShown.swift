import OttoShared

struct CarPaint: Equatable, Identifiable {
    let id: String
    let hex: String
    let source: CarPaintView

    static let all = Car3dViewKt.carPaints.map(CarPaint.init(view:))

    static func == (one: CarPaint, other: CarPaint) -> Bool {
        one.id == other.id
    }
}

struct Car3dShown {
    let file: String
    let paint: CarPaint
    let paintPicked: Bool
    let photoInstead: Bool
    let due: [String]
}

struct CarIn3d {
    let shown: Car3dShown
    let history: (String) -> SpotHistory?
    let onPaint: (CarPaint) -> Void
    let onPhotoInstead: (Bool) -> Void
}

struct SpotHistory {
    let due: [DueService]
    let noRecord: [String]
    let done: [LoggedService]
}

extension CarPaint {
    init(view: CarPaintView) {
        self.init(id: view.id, hex: view.hex, source: view)
    }
}

extension Car3dShown {
    init(view: Car3dView) {
        self.init(file: view.file, paint: CarPaint(view: view.paint), paintPicked: view.paintPicked, photoInstead: view.photoInstead, due: view.due)
    }
}

extension SpotHistory {
    init(view: PartHistoryView) {
        self.init(due: view.due.map(DueService.init(view:)), noRecord: view.noRecord, done: LoggedService.all(view.done))
    }
}
