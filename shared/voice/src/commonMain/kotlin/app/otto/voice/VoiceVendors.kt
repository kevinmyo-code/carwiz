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
    val alertCap: AlertCap? = null,
    val clips: ClipSet = ClipSet.Gemini,
    val speechToSpeech: SpeechToSpeech? = null,
)
