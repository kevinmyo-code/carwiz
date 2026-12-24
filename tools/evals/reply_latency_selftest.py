"""Self-test for reply_latency.py: invented voice logs in a temporary folder, no network.

    python tools/evals/reply_latency_selftest.py

Every line below is invented. Never paste a line of a real upload into this file, because the repository is public.
"""

from __future__ import annotations

import contextlib
import io
import json
import sys
import tempfile
from pathlib import Path

import reply_latency

SECRET = "invented-words-that-must-never-print"
SECRET_WORD = "InventedName"

GUESS_KEPT = """
1000 turn_start state=listening via=vad quiet_ms=640
4864 turn_over score=0.42 silence_ms=64 took_ms=3
4865 stt_flush sent
5000 speculation start on_pause after_last_word_ms=200 chars=12
5010 stt_flush answered
5150 speculation discarded reason=changed
5150 speculation start on_pause after_last_word_ms=350 chars=20
5195 turn_end_check score=0.97 over_score=0.42 took_ms=140
5200 end_of_turn reason=early after_last_word_ms=400 silence_ms=352
5300 stt_final ms=100 chars=22
5310 speculation kept saved_ms=0
5660 model_first_token round=1 ms=350
5700 silence_cut ms=70
5800 tts_first_text after_last_word_ms=1000
5950 silence_cut ms=115
5950 first_audio after_last_word_ms=1150
6100 silence_cut ms=90
6160 bedrock_call model=some.model-1 status=ok first_chunk_ms=500 first_text_ms=560 total_ms=1000 server_ms=810 prompt_tokens=7000 cached_tokens=6500 output_tokens=30
"""

TYPED = """
7000 typed_turn
7010 ack_played kind=Neutral after_last_word_ms=none
7600 model_first_token round=1 ms=580
7800 tool name=get_codes ms=3
"""

HELD_BY_THE_TURN_END = """
11000 turn_start state=listening via=vad quiet_ms=640
12200 speculation start on_pause after_last_word_ms=200 chars=9
13200 end_of_turn reason=cap after_last_word_ms=1200
13210 bedrock_call model=some.model-1 status=ok first_chunk_ms=600 total_ms=1000 prompt_tokens=7100 cached_tokens=7000 output_tokens=20
13300 stt_final ms=100 chars=9
13310 speculation kept saved_ms=500
13340 tts_first_text after_last_word_ms=1340
13500 first_audio after_last_word_ms=1500
"""

TOOL_FIRST = f"""
20000 turn_start state=listening via=vad quiet_ms=640
22000 end_of_turn reason=finished after_last_word_ms=400
22100 stt_final ms=100 chars=15
22100 model_request start ms=100
22150 ack_played kind=Neutral after_last_word_ms=550
22700 model_first_token round=1 ms=600
22900 bedrock_call model=some.model-1 status=ok first_chunk_ms=600 total_ms=800 prompt_tokens=7200 cached_tokens=7100 output_tokens=40
22900 tool_args name=log_service args={{"item":"{SECRET}"}}
22950 tool name=log_service ms=50
24000 tts_first_text after_last_word_ms=2400
24150 first_audio after_last_word_ms=2550
24400 bedrock_call model=some.model-1 status=ok first_chunk_ms=700 total_ms=1400 prompt_tokens=7300 cached_tokens=7200 output_tokens=50
24500 call dropped: {SECRET}
"""

LOOKED_UP_AHEAD = f"""
30000 turn_start state=listening via=vad quiet_ms=640
31700 speculation start on_pause after_last_word_ms=200 chars=18
32000 end_of_turn reason=early after_last_word_ms=500
32000 stt_final ms=0 chars=18
32010 speculation kept saved_ms=300
32010 tool_args name=code_playbook args={{"code":"{SECRET}"}}
32010 tool name=code_playbook ms=4
32010 ack_played kind=Codes after_last_word_ms=510
32300 model_first_token round=1 ms=290
32400 tts_first_text after_last_word_ms=900
32550 first_audio after_last_word_ms=1050 behind_sound_ms=130
32700 bedrock_call model=some.model-1 status=ok first_chunk_ms=600 total_ms=1000 prompt_tokens=7400 cached_tokens=7300 output_tokens=60
"""

PRIMED = f"""
400 bedrock_prime model=some.model-1 status=ok first_chunk_ms=700 total_ms=700 prompt_tokens=6900 cached_tokens=0 output_tokens=1
400 model_prime ms=700
450 model_prime failed cause=Refused: {SECRET} https://host.test/path?token={SECRET_WORD} name={SECRET_WORD}
"""

ANSWERED_BY_A_FIXED_LINE = """
40000 turn_start state=listening via=vad quiet_ms=640
44200 speculation start on_pause after_last_word_ms=200 chars=4
44200 end_of_turn reason=early after_last_word_ms=200
44300 stt_final ms=100 chars=4
44310 speculation discarded reason=unused
44310 bedrock_call model=some.model-1 status=cut first_chunk_ms=none total_ms=110 prompt_tokens=none cached_tokens=none output_tokens=none
44400 tts_first_text after_last_word_ms=400
44550 first_audio after_last_word_ms=550
50000 typed_turn
50600 model_first_token round=1 ms=590
51000 bedrock_call model=some.model-1 status=ok first_chunk_ms=590 total_ms=990 prompt_tokens=7000 cached_tokens=6900 output_tokens=20
"""

REQUEST_NEVER_SENT = """
55000 turn_start state=listening via=vad quiet_ms=640
55700 end_of_turn reason=early after_last_word_ms=200
55800 stt_final ms=100 chars=9
55810 model_request start ms=110
55900 ack_played after_last_word_ms=400
"""

GUESS_FINISHED_THEN_DISCARDED = """
60000 turn_start state=listening via=vad quiet_ms=640
64200 speculation start on_pause after_last_word_ms=200 chars=12
64900 bedrock_call model=some.model-1 status=ok first_chunk_ms=500 total_ms=700 prompt_tokens=7000 cached_tokens=6900 output_tokens=9
65800 end_of_turn reason=short after_last_word_ms=1800
65900 stt_final ms=100 chars=14
65910 speculation discarded reason=changed
65910 model_request start ms=110
66510 model_first_token round=1 ms=600
66600 tts_first_text after_last_word_ms=2600
66750 first_audio after_last_word_ms=2750
66900 bedrock_call model=some.model-1 status=cut first_chunk_ms=600 total_ms=990 prompt_tokens=7500 cached_tokens=7400 output_tokens=20
"""

REPLY_CUT_THEN_NO_TOKEN = """
400 anthropic_prime model=some.model-2 status=ok first_chunk_ms=300 total_ms=300 prompt_tokens=6900 cached_tokens=0 output_tokens=1
1000 turn_start state=listening via=vad quiet_ms=640
3000 end_of_turn reason=finished after_last_word_ms=400
3100 stt_final ms=100 chars=15
3100 model_request start ms=100
3500 model_first_token round=1 ms=400
3600 tts_first_text after_last_word_ms=1000
3750 first_audio after_last_word_ms=1150
3900 anthropic_call model=some.model-2 status=cut first_chunk_ms=400 first_text_ms=450 total_ms=800 server_ms=none prompt_tokens=7000 cached_tokens=6900 output_tokens=none
4000 turn_start state=speaking via=vad quiet_ms=640
6000 end_of_turn reason=finished after_last_word_ms=400
6100 stt_final ms=100 chars=15
6100 model_request start ms=100
6300 model_stand_in why=no_token for=call
6900 model_first_token round=1 ms=800
7000 tts_first_text after_last_word_ms=1400
7150 first_audio after_last_word_ms=1550
7300 bedrock_call model=some.model-1 status=ok first_chunk_ms=500 total_ms=1000 server_ms=850 prompt_tokens=7100 cached_tokens=7000 output_tokens=20
"""

AWAY_AFTER_A_LOOK_UP_THEN_SLOW = """
20000 turn_start state=listening via=vad quiet_ms=640
22000 end_of_turn reason=finished after_last_word_ms=400
22100 stt_final ms=100 chars=15
22100 model_request start ms=100
22500 model_first_token round=1 ms=400
22600 anthropic_call model=some.model-2 status=ok first_chunk_ms=400 total_ms=500 prompt_tokens=7200 cached_tokens=7100 output_tokens=40
22650 tool name=log_service ms=50
22800 anthropic_call model=some.model-2 status=529 first_chunk_ms=none total_ms=100 prompt_tokens=none cached_tokens=none output_tokens=none
22800 model_stand_in why=status_529 for=reply
23400 tts_first_text after_last_word_ms=1800
23550 first_audio after_last_word_ms=1950
23800 bedrock_call model=some.model-1 status=ok first_chunk_ms=500 total_ms=1000 prompt_tokens=7300 cached_tokens=0 output_tokens=50
70000 turn_start state=listening via=vad quiet_ms=640
72000 end_of_turn reason=finished after_last_word_ms=400
72100 stt_final ms=100 chars=15
72100 model_request start ms=100
75110 anthropic_call model=some.model-2 status=cut first_chunk_ms=120 first_text_ms=none total_ms=3000 prompt_tokens=none cached_tokens=none output_tokens=none
75110 model_stand_in why=slow for=call
75700 model_first_token round=1 ms=3600
75800 tts_first_text after_last_word_ms=4200
75950 first_audio after_last_word_ms=4350
76110 bedrock_call model=some.model-1 status=ok first_chunk_ms=500 total_ms=1000 server_ms=800 prompt_tokens=7600 cached_tokens=7500 output_tokens=30
"""

NO_TOKEN_AFTER_A_LOOK_UP = """
20000 turn_start state=listening via=vad quiet_ms=640
22000 end_of_turn reason=finished after_last_word_ms=400
22100 stt_final ms=100 chars=15
22100 model_request start ms=100
22500 model_first_token round=1 ms=400
22600 anthropic_call model=some.model-2 status=ok first_chunk_ms=400 total_ms=500 prompt_tokens=7200 cached_tokens=7100 output_tokens=40
22650 tool name=log_service ms=50
22700 model_stand_in why=no_token for=call
23300 tts_first_text after_last_word_ms=1700
23450 first_audio after_last_word_ms=1850
23700 bedrock_call model=some.model-1 status=ok first_chunk_ms=500 total_ms=1000 prompt_tokens=7300 cached_tokens=0 output_tokens=50
"""

NOT_ANSWERED_AT_ONCE = """
80000 turn_start state=speaking via=gate quiet_ms=0
80800 end_of_turn reason=finished after_last_word_ms=300
80900 stt_final ms=100 chars=4
80900 turn_let_go why=nod
90000 turn_start state=speaking via=gate quiet_ms=0
90800 end_of_turn reason=finished after_last_word_ms=300
90900 stt_final ms=100 chars=0
90900 turn_let_go why=no_words
90910 model_request start ms=110
91400 bedrock_call model=some.model-1 status=ok first_chunk_ms=300 total_ms=490 prompt_tokens=7000 cached_tokens=6900 output_tokens=9
91500 tts_first_text after_last_word_ms=1000
91650 first_audio after_last_word_ms=1150
95000 turn_start state=speaking via=gate quiet_ms=0
95700 speculation start on_pause after_last_word_ms=200 chars=4
95800 end_of_turn reason=finished after_last_word_ms=300
95900 stt_final ms=100 chars=4
97100 nod_waited ms=1200
97110 speculation kept saved_ms=100
97120 bedrock_call model=some.model-1 status=ok first_chunk_ms=600 total_ms=1420 prompt_tokens=7000 cached_tokens=6900 output_tokens=9
97150 tts_first_text after_last_word_ms=50
97300 first_audio after_last_word_ms=200
"""

CALL = PRIMED + GUESS_KEPT + TYPED + HELD_BY_THE_TURN_END + TOOL_FIRST + LOOKED_UP_AHEAD + ANSWERED_BY_A_FIXED_LINE + REQUEST_NEVER_SENT + GUESS_FINISHED_THEN_DISCARDED

EXPECTED = [
    "7 turn=1 audio=1150 ack=- ask=360 model=500 held=0 words=140 voice=150 end=400/early behind=48 last_words=500 guesses=2 saved=0 cached=6500/7000 connection=190 silence_cut=115",
    "7 turn=2 audio=1500 ack=- ask=210 model=600 held=490 words=40 voice=160 end=1200/cap behind=- last_words=1300 guesses=1 saved=500 cached=7000/7100 connection=- silence_cut=-",
    "7 turn=3 audio=2550 ack=550 ask=500 model=600 held=0 words=1300 voice=150 end=400/finished behind=- last_words=500 guesses=0 saved=- cached=7100/7200 connection=- silence_cut=- tools=log_service",
    "7 turn=4 audio=1180 ack=510 ask=200 model=600 held=0 words=100 voice=280 end=500/early behind=- last_words=500 guesses=1 saved=300 cached=7300/7400 connection=- silence_cut=- ahead=code_playbook",
    "7 turn=5 audio=550 ack=- ask=- model=- held=- words=- voice=- end=200/early behind=- last_words=300 guesses=1 saved=- cached=- connection=- silence_cut=-",
    "7 turn=6 audio=- ack=400 ask=- model=- held=- words=- voice=- end=200/early behind=- last_words=300 guesses=0 saved=- cached=- connection=- silence_cut=-",
    "7 turn=7 audio=2750 ack=- ask=1910 model=600 held=0 words=90 voice=150 end=1800/short behind=- last_words=1900 guesses=1 saved=- cached=7400/7500 connection=- silence_cut=-",
    "no tool first: 4 turns, 0 by the stand-in, audio median=1340 best=1150 worst=2750, 0 under 800 ms, first sound median=1325, 1 under 800 ms, medians ask=285 model=600 held=0 words=95 voice=155 connection=190",
    "tool first: 1 turns, 0 by the stand-in, audio median=2550 best=2550 worst=2550, 0 under 800 ms, first sound median=550, 1 under 800 ms, medians ask=500 model=600 held=0 words=1300 voice=150 connection=-",
]

STAND_IN_EXPECTED = [
    "8 turn=1 audio=1150 ack=- ask=500 model=400 held=0 words=100 voice=150 end=400/finished behind=- last_words=500 guesses=0 saved=- cached=6900/7000 connection=- silence_cut=-",
    "8 turn=2 audio=1550 ack=- ask=700 model=500 held=0 words=200 voice=150 end=400/finished behind=- last_words=500 guesses=0 saved=- cached=7000/7100 connection=150 silence_cut=- by=stand_in",
    "9 turn=1 audio=1950 ack=- ask=500 model=400 held=0 words=900 voice=150 end=400/finished behind=- last_words=500 guesses=0 saved=- cached=7100/7200 connection=- silence_cut=- tools=log_service by=stand_in",
    "9 turn=2 audio=4350 ack=- ask=510 model=3500 held=0 words=190 voice=150 end=400/finished behind=- last_words=500 guesses=0 saved=- cached=7500/7600 connection=200 silence_cut=- by=stand_in",
    "10 turn=1 audio=1850 ack=- ask=500 model=400 held=0 words=800 voice=150 end=400/finished behind=- last_words=500 guesses=0 saved=- cached=7100/7200 connection=- silence_cut=- tools=log_service by=stand_in",
    "no tool first: 3 turns, 2 by the stand-in, audio median=1550 best=1150 worst=4350, 0 under 800 ms, first sound median=1550, 0 under 800 ms, medians ask=510 model=500 held=0 words=190 voice=150 connection=175",
    "tool first: 2 turns, 2 by the stand-in, audio median=1900 best=1850 worst=1950, 0 under 800 ms, first sound median=1900, 0 under 800 ms, medians ask=500 model=400 held=0 words=850 voice=150 connection=-",
]

NOT_ANSWERED_AT_ONCE_EXPECTED = [
    "11 turn=1 audio=1150 ack=- ask=360 model=500 held=0 words=140 voice=150 end=400/early behind=48 last_words=500 guesses=2 saved=0 cached=6500/7000 connection=190 silence_cut=115",
    "11 turn=2 audio=- ack=- ask=- model=- held=- words=- voice=- end=300/finished behind=- last_words=400 guesses=0 saved=- cached=- connection=- silence_cut=- let_go=nod",
    "11 turn=3 audio=1150 ack=- ask=- model=- held=- words=- voice=- end=300/finished behind=- last_words=400 guesses=0 saved=- cached=- connection=- silence_cut=- let_go=no_words",
    "11 turn=4 audio=200 ack=- ask=- model=- held=- words=- voice=- end=300/finished behind=- last_words=400 guesses=1 saved=100 cached=- connection=- silence_cut=- nod_waited=1200",
    "no tool first: 1 turns, 0 by the stand-in, audio median=1150 best=1150 worst=1150, 0 under 800 ms, first sound median=1150, 0 under 800 ms, medians ask=360 model=500 held=0 words=140 voice=150 connection=190",
    "tool first: no measured turns",
]


def upload(log: str, at: str) -> str:
    entries = [line.partition(" ") for line in log.strip().splitlines() if line]
    return json.dumps({"uploaded_at": at, "turns": [{"text": SECRET}], "log": [{"at_ms": int(ms), "line": line} for ms, _, line in entries]})


def run(*argv: str) -> str:
    out = io.StringIO()
    with contextlib.redirect_stdout(out):
        reply_latency.main(list(argv))
    return out.getvalue()


def main() -> int:
    failures = []

    def check(name, ok):
        if not ok:
            failures.append(name)

    with tempfile.TemporaryDirectory() as folder:
        Path(folder, "7.json").write_text(upload(CALL, "2026-12-03T09:00:00.000000Z"))
        Path(folder, "3.json").write_text(upload(GUESS_KEPT, "2026-12-01T09:00:00.000000Z"))

        printed = run(folder, "--since", "2026-12-02T00:00:00Z")
        check("splits each turn into stages that add up to its first audio, and shows the part that the connection took", printed.splitlines() == EXPECTED)
        check("reads every upload in number order without --since", [line.split()[0] for line in run(folder).splitlines()[:5]] == ["3", "7", "7", "7", "7"])
        timeline = run(str(Path(folder, "7.json")), "--timeline")
        check("the timeline keeps the timing lines", "5310 speculation kept saved_ms=0" in timeline and "22950 tool name=log_service ms=50" in timeline)
        check("the timeline shows each silence that was left out", "5950 silence_cut ms=115" in timeline and "6100 silence_cut ms=90" in timeline)
        check("the timeline shows how sure each model was that the turn was over", "4864 turn_over score=0.42 silence_ms=64 took_ms=3" in timeline and "5195 turn_end_check score=0.97 over_score=0.42 took_ms=140" in timeline)
        check("the timeline shows how long the words at a pause took", "4865 stt_flush sent" in timeline and "5010 stt_flush answered" in timeline)
        check("the timeline shows the call start filling the prompt cache", all(line in timeline for line in ("400 bedrock_prime status=ok", "400 model_prime ms=700", "450 model_prime failed cause=Refused\n")))
        check("nothing prints a turn, a tool argument, or another log line", not any(hidden in printed + timeline for hidden in (SECRET, SECRET_WORD, "host.test", "tool_args")))

    with tempfile.TemporaryDirectory() as folder:
        for name, log in (("8", REPLY_CUT_THEN_NO_TOKEN), ("9", AWAY_AFTER_A_LOOK_UP_THEN_SLOW), ("10", NO_TOKEN_AFTER_A_LOOK_UP)):
            Path(folder, f"{name}.json").write_text(upload(log, "2026-12-24T09:00:00.000000Z"))

        check("a turn that the stand-in answered counts from its first request, and is counted", run(folder).splitlines() == STAND_IN_EXPECTED)
        timeline = run(folder, "--timeline")
        check("the timeline shows both models and why the app turned to the stand-in", all(line in timeline for line in ("400 anthropic_prime status=ok", "22800 anthropic_call status=529", "22800 model_stand_in why=status_529 for=reply", "6300 model_stand_in why=no_token for=call")))

    with tempfile.TemporaryDirectory() as folder:
        Path(folder, "11.json").write_text(upload(GUESS_KEPT + NOT_ANSWERED_AT_ONCE, "2026-12-24T09:00:00.000000Z"))

        check("a turn that was let go, or whose answer waited for Otto's sentence, stays out of the medians", run(folder).splitlines() == NOT_ANSWERED_AT_ONCE_EXPECTED)
        check("the timeline shows how long the answer to a nod waited", "97100 nod_waited ms=1200" in run(folder, "--timeline"))

    for name in failures:
        print(f"FAIL: {name}")
    print("reply_latency selftest: " + ("ok" if not failures else f"{len(failures)} failed"))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
