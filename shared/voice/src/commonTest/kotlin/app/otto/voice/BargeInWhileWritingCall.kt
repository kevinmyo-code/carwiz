package app.otto.voice

internal val bargeInWhileWritingCall = RecordedCall(
    "barge_in_while_writing",
    """
        |154 greeting_heard after_call_start_ms=1608
        |732 speaker on
        |1065 mic on
        |4543 playback_end
        |5351 turn_start state=listening via=vad quiet_ms=840
        |7440 speculation start on_pause after_last_word_ms=206 chars=16
        |7604 speculation discarded reason=changed
        |7620 speculation start on_pause after_last_word_ms=386 chars=35
        |7621 bedrock_call status=cut first_chunk_ms=none total_ms=172 output_tokens=none
        |7644 speculation discarded reason=changed
        |7646 speculation start on_pause after_last_word_ms=412 chars=46
        |7655 bedrock_call status=cut first_chunk_ms=none total_ms=23 output_tokens=none
        |7695 end_of_turn reason=early after_last_word_ms=416
        |7987 stt_final ms=291 chars=48
        |8521 model_first_token round=1 ms=525
        |8802 bedrock_call status=ok first_chunk_ms=860 total_ms=1142 output_tokens=101
        |9693 model_first_token round=2 ms=729
        |9867 tts_first_text after_last_word_ms=2587
        |10017 first_audio after_last_word_ms=2737
        |10941 bedrock_call status=ok first_chunk_ms=720 total_ms=1969 output_tokens=170
        |14368 barge_in_stop ms=0
        |14369 turn_start state=speaking via=gate quiet_ms=0
        |14423 speaker off
        |14448 speaker on
        |14845 reply_cut reason=barge_in shown_chars=644 spoken_chars=145
        |14851 speculation start on_pause after_last_word_ms=357 chars=6
        |14991 end_of_turn reason=finished after_last_word_ms=480
        |15147 stt_final ms=155 chars=7
        |15618 model_first_token round=1 ms=465
        |15779 tts_first_text after_last_word_ms=1268
        |15948 first_audio after_last_word_ms=1436
        |16214 bedrock_call status=ok first_chunk_ms=753 total_ms=1353 output_tokens=69
        |28290 mic off
        |28292 reply_cut reason=hang_up shown_chars=220 spoken_chars=158
    """.trimMargin(),
)
