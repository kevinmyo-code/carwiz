import SwiftUI

struct GarageToasts: View {
    @ObservedObject var garage: GarageModel

    var body: some View {
        if let notice = garage.shown.notesNotCleared {
            Toast(text: Words.carNotesNotCleared, key: notice, shownFor: GarageToasts.failureShownFor) {
                garage.notesNoticeGone(notice)
            }
        }
        if let notice = garage.shown.notSaved {
            Toast(text: Words.garageNotSaved, key: notice, shownFor: GarageToasts.failureShownFor) {
                garage.notSavedGone(notice)
            }
        }
        if let added = garage.added {
            Toast(text: Words.carAdded, key: added, shownFor: garage.toastShownFor) {
                garage.addedShown(added)
            }
        }
        if let logbook = garage.logbookToast {
            Toast(text: logbook.text, key: logbook.key, shownFor: garage.toastShownFor) {
                garage.logbookToastShown(logbook.key)
            }
        }
        if let failed = garage.photoFailed {
            Toast(text: failed.text, key: failed.key, shownFor: garage.toastShownFor) {
                garage.photoFailureShown(failed.key)
            }
        }
    }

    static let failureShownFor = 4.0
}
