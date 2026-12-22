import OttoShared
import SwiftUI

enum CarEntryShots {
    static func named(_ name: String) -> AnyView? {
        switch name {
        case "vin-camera": AnyView(sheet(VinSheet(current: nil, check: { _ in "Empty" }, onSave: { _ in }, onDismiss: {})))
        case "sheet-empty": AnyView(block([]))
        case "sheet-add": AnyView(sheet(AddBuildSheet(actions: .ignored, onDismiss: {})))
        case "sheet-review": AnyView(sheet(ReviewBuildSheet(sheet: printed, anotherCar: nil, onEdit: { _ in }, onSave: { _ in }, onDismiss: {})))
        case "sheet-saved": AnyView(block(printed.options.map(SheetOption.init(view:))))
        default: nil
        }
    }

    private static let printed = PrintedText.shared.sheet(lines: [
        "2TB  Sport automatic gearbox",
        "248  Steering wheel heater",
        "337  M Sport package",
        "494  Heated front seats",
        "5AC  High-beam assistant",
        "688  Harman Kardon speakers",
    ])

    private static func sheet(_ shown: some View) -> some View {
        ZStack(alignment: .bottom) {
            OttoColors.page.ignoresSafeArea()
            shown
        }
        .environment(\.fixedCamera, true)
    }

    private static func block(_ options: [SheetOption]) -> some View {
        ScrollView {
            VStack(alignment: .leading, spacing: OttoSpace.apart) {
                if let build = GarageShot.builtTruck.build {
                    BuildSection(build: build)
                }
                FactoryOptionsSection(options: options, onOpen: { _ in })
            }
            .padding(.horizontal, OttoSpace.edge)
        }
        .background(OttoColors.page.ignoresSafeArea())
    }
}
