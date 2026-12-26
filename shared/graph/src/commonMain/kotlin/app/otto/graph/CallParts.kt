package app.otto.graph

import app.otto.voice.AppControl
import app.otto.voice.AudioMode
import app.otto.voice.BuildFactsBook
import app.otto.voice.CallAudio
import app.otto.voice.CallCar
import app.otto.voice.CallLog
import app.otto.voice.CarChoice
import app.otto.voice.CarTools
import app.otto.voice.ClipPicker
import app.otto.voice.FeedbackBox
import app.otto.voice.ForgetDesk
import app.otto.voice.GuestBook
import app.otto.voice.GuestReads
import app.otto.voice.IntroBook
import app.otto.voice.Memory
import app.otto.voice.NameBook
import app.otto.voice.OttoCall
import app.otto.voice.VehicleKnowledge
import app.otto.voice.VoiceVendors
import kotlinx.datetime.TimeZone

class CallParts internal constructor(
    private val tools: CarTools,
    private val guestReads: GuestReads,
    private val guests: GuestBook,
    private val memory: Memory,
    private val choice: CarChoice,
    private val intro: IntroBook,
    private val names: NameBook,
    private val builds: BuildFactsBook,
    private val app: AppControl,
    private val forget: ForgetDesk,
    private val reports: FeedbackBox,
) {
    fun call(first: AudioMode, audio: CallAudio, vendors: VoiceVendors, clips: ClipPicker, knowledge: VehicleKnowledge, log: CallLog, car: CallCar): OttoCall =
        OttoCall(first, audio, vendors, clips, tools, guestReads, knowledge, memory, log, TimeZone::currentSystemDefault, start = car, choice = choice, intro = intro, names = names, builds = builds, guests = guests, app = app, forget = forget, reports = reports)
}
