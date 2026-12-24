package app.otto.voice

class VoiceVendors(
    val speechToText: SpeechToText,
    val model: LanguageModel,
    val textToSpeech: TextToSpeech,
    val voiceActivity: VoiceActivity,
    val turnEndModel: TurnEndModel,
    val consultant: Consultant,
    val feedback: FeedbackBox,
    val talkLedger: TalkLedger? = null,
    val accounts: AccountWatch = AccountWatch {},
    val alertCap: AlertCap? = null,
    val turnListener: TurnListener? = null,
    val voice: () -> OttoVoice = { OttoVoice.Standard },
)
