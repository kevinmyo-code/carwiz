package app.otto.voice

internal val longCallWithBargeInsCall = RecordedCall(
    "long_call_with_barge_ins",
    """
        |73 greeting_heard after_call_start_ms=1603
        |354 speaker on
        |382 mic on
        |3747 barge_in_stop ms=0
        |3747 turn_start state=listening via=gate quiet_ms=0
        |3815 speaker off
        |5732 speculation start on_pause after_last_word_ms=196 chars=12
        |5741 speculation discarded reason=changed
        |5744 speculation start on_pause after_last_word_ms=209 chars=26
        |5886 speculation discarded reason=changed
        |5890 speculation start on_pause after_last_word_ms=354 chars=37
        |6038 end_of_turn reason=finished after_last_word_ms=480
        |6305 stt_final ms=266 chars=38
        |6345 speaker on
        |6864 model_first_token round=1 ms=552
        |7200 bedrock_call status=ok first_chunk_ms=966 total_ms=1303 output_tokens=101
        |7561 playback_end
        |7889 model_first_token round=2 ms=639
        |8139 tts_first_text after_last_word_ms=2581
        |8275 first_audio after_last_word_ms=2716
        |9423 bedrock_call status=ok first_chunk_ms=631 total_ms=2166 output_tokens=183
        |37763 barge_in_stop ms=0
        |37765 turn_start state=listening via=gate quiet_ms=0
        |37829 speaker off
        |38626 speculation start on_pause after_last_word_ms=196 chars=7
        |38759 speculation discarded reason=changed
        |38761 speculation start on_pause after_last_word_ms=331 chars=13
        |38846 speculation discarded reason=kept_talking
        |39265 speculation start on_pause after_last_word_ms=195 chars=13
        |39399 speculation discarded reason=changed
        |39401 speculation start on_pause after_last_word_ms=330 chars=18
        |39427 end_of_turn reason=early after_last_word_ms=320
        |39587 stt_final ms=159 chars=21
        |39625 speaker on
        |40306 model_first_token round=1 ms=713
        |40470 tts_first_text after_last_word_ms=1362
        |40633 first_audio after_last_word_ms=1525
        |40902 barge_in_stop ms=0
        |40902 turn_start state=speaking via=gate quiet_ms=0
        |40915 speaker off
        |40944 speaker on
        |41020 bedrock_call status=ok first_chunk_ms=708 total_ms=1423 output_tokens=87
        |42049 reply_cut reason=barge_in shown_chars=313 spoken_chars=100
        |42053 speculation start on_pause after_last_word_ms=323 chars=6
        |42083 speculation discarded reason=changed
        |42087 speculation start on_pause after_last_word_ms=357 chars=9
        |42507 end_of_turn reason=extended after_last_word_ms=768
        |42631 stt_final ms=124 chars=11
        |42688 model_first_token round=1 ms=53
        |42792 tts_first_text after_last_word_ms=1053
        |43056 bedrock_call status=ok first_chunk_ms=588 total_ms=956 output_tokens=22
        |43060 first_audio after_last_word_ms=1321
        |54848 turn_start state=listening via=vad quiet_ms=2400
        |55911 speculation start on_pause after_last_word_ms=335 chars=12
        |56267 end_of_turn reason=finished after_last_word_ms=672
        |56433 stt_final ms=165 chars=13
        |56485 model_first_token round=1 ms=46
        |56791 tts_first_text after_last_word_ms=1195
        |56987 first_audio after_last_word_ms=1391
        |57436 bedrock_call status=ok first_chunk_ms=569 total_ms=1523 output_tokens=90
        |70504 barge_in_stop ms=0
        |70506 turn_start state=listening via=gate quiet_ms=0
        |70528 speaker off
        |72410 speculation start on_pause after_last_word_ms=196 chars=7
        |72558 speculation discarded reason=changed
        |72559 speculation start on_pause after_last_word_ms=345 chars=23
        |72572 end_of_turn reason=finished after_last_word_ms=352
        |72793 stt_final ms=220 chars=25
        |72837 speaker on
        |73111 model_first_token round=1 ms=306
        |73436 tts_first_text after_last_word_ms=1215
        |73600 first_audio after_last_word_ms=1379
        |73922 bedrock_call status=ok first_chunk_ms=549 total_ms=1361 output_tokens=94
        |84245 barge_in_stop ms=0
        |84247 turn_start state=listening via=gate quiet_ms=0
        |84268 speaker off
        |87975 speculation start on_pause after_last_word_ms=198 chars=37
        |88104 speculation discarded reason=changed
        |88110 speculation start on_pause after_last_word_ms=334 chars=52
        |88138 speculation discarded reason=changed
        |88144 speculation start on_pause after_last_word_ms=368 chars=55
        |88199 speculation discarded reason=kept_talking
        |91493 speculation start on_pause after_last_word_ms=197 chars=93
        |91653 speculation discarded reason=changed
        |91656 speculation start on_pause after_last_word_ms=361 chars=108
        |92506 end_of_turn reason=cap after_last_word_ms=1216
        |92636 stt_final ms=130 chars=113
        |92642 model_first_token round=1 ms=2
        |92648 tts_first_text after_last_word_ms=1358
        |92811 first_audio after_last_word_ms=1521
        |92843 speaker on
        |92998 bedrock_call status=ok first_chunk_ms=521 total_ms=1339 output_tokens=82
        |97728 barge_in_stop ms=0
        |97729 turn_start state=listening via=gate quiet_ms=0
        |97767 speaker off
        |99451 speculation start on_pause after_last_word_ms=196 chars=17
        |99635 speculation discarded reason=changed
        |99637 speculation start on_pause after_last_word_ms=382 chars=33
        |99730 end_of_turn reason=finished after_last_word_ms=480
        |99868 stt_final ms=137 chars=36
        |99906 speaker on
        |100475 model_first_token round=1 ms=601
        |100585 tts_first_text after_last_word_ms=1335
        |100748 first_audio after_last_word_ms=1498
        |100825 bedrock_call status=ok first_chunk_ms=830 total_ms=1180 output_tokens=52
        |109812 turn_start state=listening via=vad quiet_ms=659
        |111331 speculation start on_pause after_last_word_ms=196 chars=5
        |111468 speculation discarded reason=changed
        |111475 speculation start on_pause after_last_word_ms=339 chars=25
        |111495 end_of_turn reason=early after_last_word_ms=320
        |111512 stt_final_piece ms=17 chars=8
        |111513 speculation discarded reason=changed
        |111515 speculation start ms=20 after_last_word_ms=340 chars=32
        |111698 stt_final ms=202 chars=33
        |112054 model_first_token round=1 ms=350
        |112321 tts_first_text after_last_word_ms=1145
        |112440 bedrock_call status=ok first_chunk_ms=537 total_ms=923 output_tokens=70
        |112475 first_audio after_last_word_ms=1299
        |112980 model_first_token round=2 ms=520
        |113187 bedrock_call status=ok first_chunk_ms=514 total_ms=721 output_tokens=29
        |123527 turn_start state=listening via=gate quiet_ms=619
        |124406 end_of_turn reason=early after_last_word_ms=320
        |124416 stt_final_piece ms=10 chars=5
        |124424 speculation start ms=18 after_last_word_ms=338 chars=4
        |124487 stt_final_piece ms=81 chars=17
        |124488 speculation discarded reason=changed
        |124490 speculation start ms=84 after_last_word_ms=404 chars=19
        |124574 stt_final ms=167 chars=21
        |125114 model_first_token round=1 ms=535
        |125435 bedrock_call status=ok first_chunk_ms=619 total_ms=942 output_tokens=64
        |126043 model_first_token round=2 ms=597
        |126248 tts_first_text after_last_word_ms=2162
        |126396 first_audio after_last_word_ms=2309
        |127169 bedrock_call status=ok first_chunk_ms=592 total_ms=1719 output_tokens=130
        |135660 mic off
        |135661 reply_cut reason=hang_up shown_chars=419 spoken_chars=196
        |135686 speaker off
    """.trimMargin(),
)
