package app.otto.voice

internal val bargeInAfterTheReplyCall = RecordedCall(
    "barge_in_after_the_reply",
    """
        |92 greeting_heard after_call_start_ms=1606
        |301 speaker on
        |660 mic on
        |3699 playback_end
        |4509 turn_start state=listening via=vad quiet_ms=840
        |5200 speculation start on_pause after_last_word_ms=352 chars=8
        |5222 speculation discarded reason=changed
        |5225 speculation start on_pause after_last_word_ms=379 chars=14
        |6255 bedrock_call status=ok first_chunk_ms=739 total_ms=1013 output_tokens=34
        |6705 end_of_turn reason=short after_last_word_ms=1824
        |6852 stt_final ms=146 chars=15
        |6877 model_first_token round=1 ms=18
        |6904 tts_first_text after_last_word_ms=2023
        |7036 first_audio after_last_word_ms=2155
        |12980 turn_start state=listening via=vad quiet_ms=659
        |16829 speculation start on_pause after_last_word_ms=196 chars=34
        |16956 speculation discarded reason=changed
        |16960 speculation start on_pause after_last_word_ms=328 chars=54
        |16990 speculation discarded reason=changed
        |16993 speculation start on_pause after_last_word_ms=361 chars=62
        |17114 end_of_turn reason=finished after_last_word_ms=480
        |17310 stt_final ms=195 chars=65
        |17546 model_first_token round=1 ms=231
        |17707 tts_first_text after_last_word_ms=1072
        |17775 bedrock_call status=ok first_chunk_ms=545 total_ms=774 output_tokens=38
        |17855 first_audio after_last_word_ms=1220
        |24138 turn_start state=listening via=vad quiet_ms=659
        |25943 speculation start on_pause after_last_word_ms=195 chars=19
        |26077 end_of_turn reason=early after_last_word_ms=320
        |26169 stt_final_piece ms=91 chars=28
        |26170 speculation discarded reason=changed
        |26172 speculation start ms=95 after_last_word_ms=415 chars=45
        |26221 stt_final ms=143 chars=48
        |26799 model_first_token round=1 ms=572
        |26969 tts_first_text after_last_word_ms=1212
        |27142 first_audio after_last_word_ms=1384
        |27284 bedrock_call status=ok first_chunk_ms=620 total_ms=1105 output_tokens=64
        |38598 barge_in_stop ms=0
        |38600 turn_start state=listening via=gate quiet_ms=0
        |38608 speaker off
        |43182 speculation start on_pause after_last_word_ms=195 chars=54
        |43342 speculation discarded reason=changed
        |43345 speculation start on_pause after_last_word_ms=357 chars=79
        |43390 speculation discarded reason=changed
        |43393 speculation start on_pause after_last_word_ms=406 chars=87
        |43508 end_of_turn reason=finished after_last_word_ms=512
        |43616 stt_final ms=106 chars=92
        |43961 model_first_token round=1 ms=342
        |44060 tts_first_text after_last_word_ms=1063
        |44223 first_audio after_last_word_ms=1226
        |44247 speaker on
        |44369 bedrock_call status=ok first_chunk_ms=565 total_ms=974 output_tokens=47
        |54380 turn_start state=listening via=vad quiet_ms=1119
        |54964 end_of_turn reason=early after_last_word_ms=288
        |55015 stt_final_piece ms=51 chars=7
        |55017 speculation start ms=53 after_last_word_ms=341 chars=7
        |55132 stt_final ms=168 chars=8
        |55598 model_first_token round=1 ms=461
        |55663 bedrock_call status=ok first_chunk_ms=578 total_ms=644 output_tokens=13
        |55664 tts_first_text after_last_word_ms=988
        |55823 first_audio after_last_word_ms=1147
        |64132 mic off
    """.trimMargin(),
)
