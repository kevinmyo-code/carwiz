struct CarCheckActions {
    let onType: (String) -> Void
    let onReason: (CheckShown.Reason) -> Void
    let onLookUp: () -> Void
    let onLookUpAgain: () -> Void
    let onFixVin: () -> Void
    let onKeepVin: () -> Void
    let onReportsAgain: () -> Void
    let onStartOver: () -> Void
    let onOpenCar: (String) -> Void
    let onOpenAdapter: () -> Void
    let read: ScanActions

    static let ignored = CarCheckActions(
        onType: { _ in },
        onReason: { _ in },
        onLookUp: {},
        onLookUpAgain: {},
        onFixVin: {},
        onKeepVin: {},
        onReportsAgain: {},
        onStartOver: {},
        onOpenCar: { _ in },
        onOpenAdapter: {},
        read: ScanActions(onStart: {}, onPick: { _ in }, onOpenAppSettings: {}, onDismiss: {})
    )
}
