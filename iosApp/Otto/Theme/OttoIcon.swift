import SwiftUI

enum OttoIcon: String {
    case app = "ic_app"
    case back = "ic_back"
    case chat = "ic_chat"
    case check = "ic_check"
    case delete = "ic_delete"
    case down = "ic_down"
    case dial = "ic_otto_dial"
    case engine = "ic_engine"
    case gauge = "ic_gauge"
    case moon = "ic_moon"
    case mute = "ic_mute"
    case hangUp = "ic_hang_up"
    case history = "ic_history"
    case link = "ic_link"
    case next = "ic_next"
    case photo = "ic_photo"
    case send = "ic_send"
    case settings = "ic_settings"
    case speaker = "ic_speaker"
    case sun = "ic_sun"
}

struct Punched: View {
    let icon: OttoIcon
    var size: CGFloat = OttoSize.icon

    var body: some View {
        Image(icon.rawValue)
            .renderingMode(.template)
            .resizable()
            .frame(width: size, height: size)
            .accessibilityHidden(true)
    }
}
