import SwiftUI

enum OttoIcon: String {
    case app = "ic_app"
    case back = "ic_back"
    case car = "ic_car"
    case chat = "ic_chat"
    case check = "ic_check"
    case close = "ic_close"
    case delete = "ic_delete"
    case down = "ic_down"
    case dial = "ic_otto_dial"
    case engine = "ic_engine"
    case garage = "ic_garage"
    case gauge = "ic_gauge"
    case mute = "ic_mute"
    case hangUp = "ic_hang_up"
    case history = "ic_history"
    case link = "ic_link"
    case linkBox = "ic_link_box"
    case linkInnerArc = "ic_link_inner_arc"
    case linkOuterArc = "ic_link_outer_arc"
    case next = "ic_next"
    case photo = "ic_photo"
    case plus = "ic_plus"
    case send = "ic_send"
    case settings = "ic_settings"
    case speaker = "ic_speaker"
    case thumbsDown = "ic_thumbs_down"
    case thumbsUp = "ic_thumbs_up"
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
