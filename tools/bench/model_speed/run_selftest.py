"""Self-test for run.py: a stand-in for each service on this machine, no network, no key, and no AWS login.

    python tools/bench/model_speed/run_selftest.py
"""

from __future__ import annotations

import contextlib
import dataclasses
import datetime
import http.client
import io
import json
import struct
import subprocess
import sys
import tempfile
import threading
from collections.abc import Iterator
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from unittest import mock

import run
import aws_login
import line
import models

RUNNER = Path(__file__).with_name("run.py")
LOGIN = {"AccessKeyId": "AKIDEXAMPLE", "SecretAccessKey": "not-a-secret", "SessionToken": "token/with+signs=="}
SIGNED_BY_BOTOCORE = "b66867d7b1f3e56cb42b3e5c9c6077c07e81c7ba2111214d473181914b72ebaf"
HOST = "bedrock-runtime.us-east-2.amazonaws.com"
CONVERSE_PATH = "/model/us.anthropic.claude-haiku-4-5-20251001-v1%3A0/converse-stream"
KEYS = "ANTHROPIC_API_KEY=ant-key\nCLOUDFLARE_ACCOUNT_ID=account\nCLOUDFLARE_API_TOKEN=cf-key\n"
PAUSE_S = 0.005
CACHE_POINT = {"cachePoint": {"type": "default"}}
CONVERSE = {
    "system": [{"text": "You are Otto."}, CACHE_POINT],
    "messages": [
        {"role": "user", "content": [{"text": "Any recalls?"}]},
        {"role": "assistant", "content": [{"toolUse": {"toolUseId": "call_0", "name": "look_up_known_issues", "input": {"part": "airbag"}}}]},
        {"role": "user", "content": [{"toolResult": {"toolUseId": "call_0", "content": [{"json": {"result": "none"}}]}}, {"text": "Answer now."}]},
        {"role": "assistant", "content": [{"text": "None."}, CACHE_POINT]},
        {"role": "user", "content": [{"text": f"{run.ASKED_IN_CALL}\n\nLive data is not available."}]},
    ],
    "toolConfig": {"tools": [{"toolSpec": {"name": "look_up_known_issues", "description": "Recalls.", "inputSchema": {"json": {"type": "object"}}}}, CACHE_POINT]},
    "inferenceConfig": {"maxTokens": 800},
}
REPLY = ["[tone: ", "advisor] Every", " 5,000 miles.", " Do it", " sooner."]


def frame(kind: str, event: dict, message: str = "event") -> bytes:
    headers = b"".join(struct.pack(">B", len(name)) + name.encode() + b"\x07" + struct.pack(">H", len(value)) + value.encode()
                       for name, value in ((f":{message}-type", kind), (":message-type", message)))
    payload = json.dumps(event).encode()
    return struct.pack(">III", 16 + len(headers) + len(payload), len(headers), 0) + headers + payload + b"\0\0\0\0"


def sent(event: dict) -> bytes:
    return f"event: {event.get('type', 'chunk')}\ndata: {json.dumps(event)}\n\n".encode()


def bedrock_reply(words: list[str]) -> list[bytes]:
    usage = {"inputTokens": 1_000, "outputTokens": 20, "cacheReadInputTokens": 5_000, "cacheWriteInputTokens": 0, "totalTokens": 6_020}
    return [frame("messageStart", {"role": "assistant"}), *(frame("contentBlockDelta", {"delta": {"text": word}, "contentBlockIndex": 0}) for word in words),
            frame("messageStop", {"stopReason": "end_turn"}), frame("metadata", {"usage": usage, "metrics": {"latencyMs": 77}})]


def anthropic_reply(words: list[str]) -> list[bytes]:
    usage = {"input_tokens": 1_000, "cache_creation_input_tokens": 0, "cache_read_input_tokens": 5_000, "output_tokens": 1}
    return [sent({"type": "message_start", "message": {"usage": usage}}), sent({"type": "content_block_start", "index": 0, "content_block": {"type": "text", "text": ""}}),
            *(sent({"type": "content_block_delta", "index": 0, "delta": {"type": "text_delta", "text": word}}) for word in words),
            sent({"type": "message_delta", "delta": {"stop_reason": "end_turn"}, "usage": {"output_tokens": 20}}), sent({"type": "message_stop"})]


def chat_reply(words: list[str]) -> list[bytes]:
    usage = {"prompt_tokens": 6_000, "completion_tokens": 20, "prompt_tokens_details": {"cached_tokens": 5_000}}
    return [*(sent({"choices": [{"index": 0, "delta": {"content": word}}]}) for word in words), sent({"choices": [], "usage": usage}), b"data: [DONE]\n\n"]


class Service(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"
    connections = 0
    seen: list[tuple[str, dict]] = []
    refusals: list[tuple[int, bytes]] = []

    def setup(self):
        super().setup()
        Service.connections += 1

    def do_POST(self):
        body = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        Service.seen.append((self.path, body))
        if Service.refusals and "/v1/messages" in self.path:
            status, said = Service.refusals.pop(0)
            self.send_response(status)
            self.send_header("retry-after", "0")
            self.send_header("Content-Length", str(len(said)))
            self.end_headers()
            self.wfile.write(said)
            return
        reply = bedrock_reply if "/model/" in self.path else anthropic_reply if "/v1/messages" in self.path else chat_reply
        self.send_response(200)
        self.send_header("Transfer-Encoding", "chunked")
        self.end_headers()
        for piece in reply(REPLY):
            self.wfile.write(f"{len(piece):x}\r\n".encode() + piece + b"\r\n")
        self.wfile.write(b"0\r\n\r\n")

    def log_message(self, *args):
        pass


class PieceClock:
    """The runner's clock. It moves only when the runner asks for the next piece of a reply, so a slow machine tells the same times."""

    def __init__(self) -> None:
        self.now = 0.0
        self.read = line.pieces

    def perf_counter(self) -> float:
        return self.now

    def pieces(self, answer: http.client.HTTPResponse) -> Iterator[bytes]:
        for piece in self.read(answer):
            yield piece
            self.now += PAUSE_S


def events(model: str, chunks: list[bytes]) -> list:
    return list(models.MODELS[model].events(iter(chunks)))


def main() -> int:
    failures = []

    def check(name: str, ok: bool) -> None:
        if not ok:
            failures.append(name)

    started = subprocess.run([sys.executable, str(RUNNER), "--help"], capture_output=True, text=True)
    check("the runner starts", started.returncode == 0)
    refused = subprocess.run([sys.executable, str(RUNNER)], capture_output=True, text=True)
    check("a paid run without the owner's approval stops", refused.returncode == 2 and "--confirm-spend" in refused.stderr)

    clock = datetime.datetime(2026, 12, 23, 3, 30, tzinfo=datetime.timezone.utc)
    signed = aws_login.signed(LOGIN, "us-east-2", HOST, CONVERSE_PATH, b'{"messages": []}', clock)
    check("the signature is the one that Amazon's own library makes", signed["authorization"].endswith(f"Signature={SIGNED_BY_BOTOCORE}"))

    for name, minutes, asks in (("a login that is about to run out is asked for again", 0, 2), ("a login that still works is kept", 14, 1)):
        ends = datetime.datetime.now(datetime.timezone.utc) + datetime.timedelta(minutes=minutes)
        with mock.patch.object(aws_login, "credentials", return_value={**LOGIN, "Expiration": ends.isoformat()}) as asked:
            aws_login.Login("carwiz").fresh()
        check(name, asked.call_count == asks)

    asked = json.loads(models.MODELS["haiku-5.5-anthropic"].post("claude-haiku-5-5", CONVERSE, {"ANTHROPIC_API_KEY": "k"}).body)
    cached = {"cache_control": {"type": "ephemeral"}}
    check("Anthropic gets a cache mark where Bedrock gets a cache point",
          asked["system"] == [{"type": "text", "text": "You are Otto.", **cached}] and cached.items() <= asked["tools"][-1].items() and cached.items() <= asked["messages"][3]["content"][0].items())
    check("Anthropic gets a look-up and its result", asked["messages"][1]["content"][0] == {"type": "tool_use", "id": "call_0", "name": "look_up_known_issues", "input": {"part": "airbag"}}
          and asked["messages"][2]["content"] == [{"type": "tool_result", "tool_use_id": "call_0", "content": '{"result": "none"}'}, {"type": "text", "text": "Answer now."}])
    for effort in ("low", "high"):
        at = json.loads(models.MODELS[f"haiku-5.5-{effort}"].post("m", CONVERSE, {"ANTHROPIC_API_KEY": "k"}).body)
        check(f"one Haiku 5.5 runs at {effort} effort", at["output_config"] == {"effort": effort} and at["thinking"] == {"type": "disabled"} and "output_config" not in asked)
    check("only Haiku 5.5 is told not to think", asked["thinking"] == {"type": "disabled"} and "thinking" not in json.loads(models.MODELS["haiku-4.5-anthropic"].post("m", CONVERSE, {"ANTHROPIC_API_KEY": "k"}).body))

    chat = json.loads(models.MODELS["phonellm-mini"].post("m", CONVERSE, {"CLOUDFLARE_ACCOUNT_ID": "a", "CLOUDFLARE_API_TOKEN": "t", "SESSION": "s"}).body)["messages"]
    check("Cloudflare gets the brief first, and a look-up's result before the words of the same turn", [said["role"] for said in chat] == ["system", "user", "assistant", "tool", "user", "assistant", "user"])
    check("Cloudflare gets a look-up's arguments as text", chat[2]["tool_calls"][0]["function"] == {"name": "look_up_known_issues", "arguments": '{"part": "airbag"}'})

    said = [models.Words(word) for word in REPLY]
    for name, reply in ((run.TODAY, bedrock_reply), ("haiku-5.5-anthropic", anthropic_reply), ("phonellm-mini", chat_reply)):
        whole = b"".join(reply(REPLY))
        got = events(name, [whole[at:at + 1] for at in range(len(whole))])
        check(f"{name}'s reply reads the same however the network cuts it", got[:-1] == said and got[-1].usage["cacheReadInputTokens"] == 5_000 and got[-1].usage["inputTokens"] == 1_000)
    look_ups = ((run.TODAY, frame("contentBlockStart", {"start": {"toolUse": {"name": "consult", "toolUseId": "t"}}})),
                ("haiku-5.5-anthropic", sent({"type": "content_block_start", "content_block": {"type": "tool_use", "name": "consult"}})),
                ("phonellm-mini", sent({"choices": [{"delta": {"tool_calls": [{"index": 0, "function": {"name": "consult", "arguments": ""}}]}}]})))
    for name, piece in look_ups:
        check(f"{name}'s look-up is seen", next(models.MODELS[name].events(iter([piece]))) == models.Called("consult"))
    try:
        events(run.TODAY, [frame("throttlingException", {"message": "slow down"}, "exception")])
        check("an error in the middle of a reply is not taken for its end", False)
    except models.Broken as broken:
        check("an error in the middle of a reply says what it was", "throttlingException" in str(broken))

    check("words count only after the tone tag closes", [line.spoken(text) for text in ("[to", "[tone: calm]", "[tone: calm] Yes", " Yes ")] == ["", "", "Yes", "Yes "])
    check("a decimal point does not end a sentence", line.SENTENCE.search("The 2.4 is fine") is None and line.SENTENCE.search('He said "go." Then') is not None)

    server = ThreadingHTTPServer(("127.0.0.1", 0), Service)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    here = {name: dataclasses.replace(model, endpoint=f"http://127.0.0.1:{server.server_port}") for name, model in models.MODELS.items()}
    dump = {"case": run.CALL, "topics": [], "model": "claude-haiku-5-5", "body": {}, "stand_in": {"model": run.prices.HAIKU_MODEL, "body": CONVERSE}}
    case = {"name": run.CALL, "expect": {"reply_matches": ["5,000"]}}

    def ran(*argv: str) -> tuple[str, list[dict]]:
        clock = PieceClock()
        with tempfile.TemporaryDirectory() as folder, mock.patch.object(run.aws_login, "credentials", return_value=LOGIN), \
                mock.patch.object(run.run_gates, "BODIES", Path(folder, "gates")), mock.patch.object(run.run_gates, "CASES", Path(folder, "cases")), \
                mock.patch.object(line.time, "perf_counter", clock.perf_counter), mock.patch.object(line, "pieces", clock.pieces), \
                contextlib.redirect_stdout(io.StringIO()) as out:
            for kept, content in ((run.run_gates.BODIES, dump), (run.run_gates.CASES, case)):
                kept.mkdir()
                (kept / f"{run.CALL}.json").write_text(json.dumps(content), encoding="utf-8")
            keys = Path(folder, "keys.txt")
            keys.write_text(KEYS, encoding="utf-8-sig")
            run.main(["--confirm-spend", "--properties", str(keys), "--out", folder, *argv], here)
            kind = run.ANSWERS if "--answers" in argv else run.SPEED
            return out.getvalue(), json.loads(Path(folder, f"{kind}.json").read_text(encoding="utf-8"))

    told, rows = ran()
    timed = [row for row in rows if row["item"] != "warm up"]
    check("every model answers every question once", sorted((row["model"], row["item"]) for row in timed) == sorted((name, question) for name in here for question in json.loads(run.QUESTIONS.read_text(encoding="utf-8"))))
    check("each model goes first in turn", {row["model"] for row in timed[::len(here)]} == set(here))
    check("a model keeps one connection for the whole run", Service.connections == len(here) * (1 + line.TRIPS))
    check("the first sentence comes after the first word and before the end", all(row["words_ms"] < row["sentence_ms"] < row["total_ms"] for row in timed))
    check("the words come after the wait for the tag", all(row["words_ms"] >= PAUSE_S * 1_000 for row in timed))
    check("the question replaces the dumped one, over the same live data", all(body["messages"][-1]["content"][0]["text"].endswith("Live data is not available.") for path, body in Service.seen if "/model/" in path))
    check("the cost is counted from the tokens", abs(next(row for row in rows if row["model"] == "haiku-5.5-anthropic")["usd"] - (1_000 * 0.10 + 5_000 * 0.01 + 20 * 0.50) / 1e6) < 1e-12)
    check("no key is printed or saved", not any(key in told + json.dumps(rows) for key in ("ant-key", "cf-key", "not-a-secret")))

    told, rows = ran("--answers", "--models", "haiku-5.5-anthropic")
    check("the answers of today's model and the named one are checked", {row["model"] for row in rows} == {run.TODAY, "haiku-5.5-anthropic"} and "1 of 1 cases passed, today's model 1" in told)
    _, rows = ran("--models", "haiku-5.5-anthropic")
    check("only the named model is timed against today's", {row["model"] for row in rows} == {run.TODAY, "haiku-5.5-anthropic"})

    Service.seen.clear()
    with tempfile.TemporaryDirectory() as folder:
        brief = Path(folder, "lines.txt")
        brief.write_text("Say you.\n", encoding="utf-8-sig")
        told, rows = ran("--answers", "--models", "haiku-5.5-anthropic", "--alone", "--runs", "2", "--brief", str(brief))
    check("a model can be checked alone, more than once", [row["item"] for row in rows] == [f"{run.CALL} #1", f"{run.CALL} #2"] and "haiku-5.5-anthropic: 2 of 2 cases passed. Failed: none" in told)
    check("new wording goes at the end of the brief, inside what the cache keeps", all(body["system"] == [{"type": "text", "text": "You are Otto."}, {"type": "text", "text": "Say you.", **cached}] for _, body in Service.seen))

    with tempfile.TemporaryDirectory() as folder:
        asked = Path(folder, "asked.json")
        asked.write_text(json.dumps(["Belt or chain?"]), encoding="utf-8-sig")
        _, rows = ran("--models", "haiku-5.5-anthropic", "--alone", "--questions", str(asked))
    check("other questions can be asked in the same call", [row["item"] for row in rows] == ["warm up", "Belt or chain?"])

    told, rows = ran("--cap", "0.002")
    check("the run stops at its cap", "stopped: spent" in told and sum(row["usd"] for row in rows) < 0.01)

    Service.refusals = [(429, b"{}")]
    _, rows = ran("--answers", "--models", "haiku-5.5-anthropic")
    check("a busy service is asked again", not any("failed" in row for row in rows))
    Service.refusals = [(401, b"no such key: ant-key")] * sum("ANTHROPIC_API_KEY" in model.needs for model in here.values())
    told, rows = ran()
    check("a refused key drops its models and the others go on", "HTTP 401: no such key: <ANTHROPIC_API_KEY>" in told and "ant-key" not in told
          and {row["model"] for row in rows if "failed" not in row} == {run.TODAY, "phonellm-mini"})
    Service.refusals = [(401, b"{}")]
    try:
        ran("--answers", "--models", "haiku-5.5-anthropic")
        check("the run stops when only today's model answers", False)
    except SystemExit as stopped:
        check("the run says that it has nothing to compare", "nothing to compare" in str(stopped))
    server.shutdown()

    pairs = [{"model": name, "item": str(item), "sentence_ms": ms + item} for name, ms in ((run.TODAY, 500), ("fast", 380)) for item in range(9)]
    check("the gap is measured question by question", run.against_today(pairs, "fast") == "fast: first sentence against today's -120 ms (95% range -120 to -120, 9 pairs)")
    check("nine replies in ten beat the slow time", run.slow(list(range(1, 21))) == "18")

    for name in failures:
        print(f"FAIL: {name}")
    print(f"model_speed selftest: {f'{len(failures)} failed' if failures else 'ok'}")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
