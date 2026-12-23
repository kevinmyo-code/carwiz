import SwiftUI

enum CarSheet {
    case rename
    case vin
    case delete
    case options(OptionsSheet)
    case part(String, onClose: () -> Void)
    case paint
}

struct CarSheets: View {
    let car: GarageShown.Car
    let open: CarSheet
    let synced: Bool
    let actions: CarActions
    let onOpen: (CarSheet?) -> Void

    var body: some View {
        switch open {
        case .rename:
            RenameSheet(
                current: car.name,
                onRename: { name in
                    onOpen(nil)
                    actions.onRename(name)
                },
                onDismiss: { onOpen(nil) }
            )
        case .vin:
            if car.vinChangeable {
                VinSheet(
                    current: car.vin,
                    check: actions.vinCheck,
                    onSave: { typed in
                        onOpen(nil)
                        actions.onTypeVin(typed)
                    },
                    onDismiss: { onOpen(nil) }
                )
            }
        case .delete:
            ConfirmSheet(
                title: Words.deleteCarTitle(car.name),
                message: Words.deleteCarBody,
                secondMessage: synced ? Words.deleteOnAllPhones : nil,
                action: Words.delete,
                onConfirm: {
                    onOpen(nil)
                    actions.onDelete()
                },
                onDismiss: { onOpen(nil) }
            )
        case let .part(spot, onClose):
            CarPartSheet(spot: spot, history: actions.in3d?.history(spot), onDismiss: {
                onOpen(nil)
                onClose()
            })
        case .paint:
            if let in3d = actions.in3d {
                CarPaintSheet(picked: in3d.shown.paintPicked ? in3d.shown.paint : nil, onPick: in3d.onPaint, onDismiss: { onOpen(nil) })
            }
        case let .options(sheet):
            FactoryOptionsSheets(open: sheet, options: car.options, actions: actions.sheet, onOpen: { next in onOpen(next.map(CarSheet.options)) })
        }
    }
}
