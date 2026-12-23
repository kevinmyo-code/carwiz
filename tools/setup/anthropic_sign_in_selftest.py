from __future__ import annotations

import base64
import contextlib
import hashlib
import io
import json
import os
import re
import subprocess
import sys
import tempfile
import time
from pathlib import Path
from unittest import mock

import anthropic_sign_in

ROOT = Path(__file__).resolve().parents[2]
SERVER_CLAIMS = re.search(r"^  CLAIMS = \{(.*)\}", (ROOT / "backend/app/voice_keys/anthropic_access_token.rb").read_text(), re.MULTILINE)[1]
CLAIMS = dict(re.findall(r'(\w+): "([^"]*)"', SERVER_CLAIMS))
ORGANIZATION = "6b1f0c1e-52a4-4c0b-9a55-0d6f6c1f3a7e"
RULE = "fdrl_01Test"
IDS = ("--organization", ORGANIZATION, "--rule", RULE)
TOKEN = "token-sentinel"
SIGNATURES = 40
P256_POINT_FOLLOWS = bytes.fromhex("3059301306072a8648ce3d020106082a8648ce3d03010703420004")
SHORT_AND_HIGH = (
	(bytes.fromhex("3006020101020102"), bytes(31) + b"\x01" + bytes(31) + b"\x02"),
	(bytes.fromhex("3046022100") + b"\xff" * 32 + bytes.fromhex("022100") + b"\x80" * 32, b"\xff" * 32 + b"\x80" * 32),
	(bytes.fromhex("3044021f") + b"\x7f" * 31 + bytes.fromhex("022100") + b"\x90" * 32, b"\x00" + b"\x7f" * 31 + b"\x90" * 32),
	(bytes.fromhex("3044022100") + b"\x90" * 32 + bytes.fromhex("021f") + b"\x7f" * 31, b"\x90" * 32 + b"\x00" + b"\x7f" * 31),
)
FAKE_GH = """#!{python}
import json, sys
json.dump([sys.argv[1:], sys.stdin.read()], open({seen!r}, "w"))
sys.exit({code})
"""


class Anthropic:
	def __init__(self, sign_in=200, model=200, down=False, **answer):
		self.sign_in, self.model, self.down = sign_in, model, down
		self.answer = {"access_token": TOKEN, "expires_in": 600, "scope": "workspace:inference", **answer}
		self.calls = []

	def __call__(self, method, path, headers, body=None):
		self.calls.append((method, path, headers, body))
		if self.down:
			raise ConnectionRefusedError(TOKEN)
		return (self.sign_in if method == "POST" else self.model), json.dumps(self.answer).encode()

	def exchange(self):
		return json.loads(self.calls[0][3])


def run(*argv, ask=None, keep=None):
	kept, out = [], io.StringIO()
	with contextlib.redirect_stdout(out), contextlib.redirect_stderr(out):
		code = anthropic_sign_in.main([str(part) for part in argv], ask or Anthropic(), keep or kept.append)
	return code, kept, out.getvalue()


def decoded(text):
	return base64.urlsafe_b64decode(text + "=" * (-len(text) % 4))


def der_number(raw):
	number = int.from_bytes(raw, "big")
	size = number.bit_length() // 8 + 1
	return bytes([2, size]) + number.to_bytes(size, "big")


def signature_holds(jwt, key, folder):
	signed, _, signature = jwt.rpartition(".")
	raw = decoded(signature)
	if len(raw) != 64:
		return False
	numbers = der_number(raw[:32]) + der_number(raw[32:])
	(folder / "signature").write_bytes(bytes([0x30, len(numbers)]) + numbers)
	(folder / "public.der").write_bytes(P256_POINT_FOLLOWS + decoded(key["x"]) + decoded(key["y"]))
	command = ["openssl", "dgst", "-sha256", "-verify", folder / "public.der", "-keyform", "DER", "-signature", folder / "signature"]
	return subprocess.run(command, input=signed.encode(), capture_output=True).returncode == 0


def leaks(out, pem, ask):
	assertions = [json.loads(body)["assertion"] for *_, body in ask.calls if body]
	return any(secret in out for secret in (TOKEN, "Traceback", *assertions, *pem.splitlines()))


def saved_through_fake_gh(folder, value, code):
	seen = folder / "gh-saw.json"
	fake = folder / "bin" / ("gh.py" if os.name == "nt" else "gh")
	fake.parent.mkdir(exist_ok=True)
	fake.write_text(FAKE_GH.format(python=sys.executable, seen=str(seen), code=code))
	fake.chmod(0o755)
	if os.name == "nt":
		fake.with_suffix(".cmd").write_text(f'@"{sys.executable}" "%~dp0gh.py" %*\n')
	with mock.patch.dict(os.environ, PATH=str(fake.parent)):
		try:
			anthropic_sign_in.save_secret(value)
			saved = True
		except anthropic_sign_in.Refused:
			saved = False
	return saved, *json.loads(seen.read_text())


def gh_fails(value):
	raise anthropic_sign_in.Refused("gh did not save the secret.")


def check_all(check, folder):
	key_file = folder / "sign-in.pem"
	code, _, out = run("make", key_file)
	pem = key_file.read_text()
	printed = re.search(r"^Inline keys: (.*)$", out, re.MULTILINE)[1]
	keys = json.loads(printed)
	key = keys[0]
	thumbprint = hashlib.sha256(f'{{"crv":"P-256","kty":"EC","x":"{key["x"]}","y":"{key["y"]}"}}'.encode()).digest()
	check("make prints what the Console needs, in the order it asks", code == 0 and out.splitlines() == [
		"In the Anthropic Console, open Workload identity, choose Register issuer, and enter:",
		"Name: otto-server",
		f"Issuer URL: {CLAIMS['iss']}",
		f"Inline keys: {printed}",
		"Then choose Connect workload, Registered issuer, and enter:",
		f"Subject: {CLAIMS['sub']}",
		"Scope: workspace:inference",
		"Token lifetime: 10 minutes",
	])
	check("make prints no part of the private key", not any(line in out for line in pem.splitlines()))
	check("the key set holds one public key and nothing else", isinstance(keys, list) and len(keys) == 1 and set(key) == {"kty", "crv", "x", "y", "kid", "use", "alg"})
	check("the public key says what it is for", [key[name] for name in ("kty", "crv", "use", "alg")] == ["EC", "P-256", "sig", "ES256"])
	check("the key id is the RFC 7638 thumbprint", decoded(key["kid"]) == thumbprint)

	code, _, _ = run("make", key_file)
	check("make refuses a file that exists, and leaves it alone", code == 1 and key_file.read_text() == pem)
	inside = ROOT / "tools" / "sign-in-selftest.pem"
	code, _, _ = run("make", inside)
	check("make refuses a path inside the repository", code == 1 and not inside.exists())
	inside.unlink(missing_ok=True)

	for der, raw in SHORT_AND_HIGH:
		check(f"a signature of {len(der)} bytes becomes 64 bytes", anthropic_sign_in.raw_signature(der) == raw)

	jtis = set()
	for _ in range(SIGNATURES):
		key_file.write_text(pem)
		ask = Anthropic()
		started = int(time.time())
		code, kept, out = run("save", key_file, *IDS, ask=ask)
		jwt = ask.exchange()["assertion"]
		header, claims = (json.loads(decoded(part)) for part in jwt.split(".")[:2])
		jtis.add(claims.pop("jti"))
		issued, ends = claims.pop("iat"), claims.pop("exp")
		check("the signature holds for the key that make printed", signature_holds(jwt, key, folder))
		check("the header names the key", header == {"alg": "ES256", "kid": key["kid"]})
		check("the claims match the server's", claims == CLAIMS)
		check("the assertion lasts 10 minutes from now", started <= issued <= time.time() and ends == issued + 600)
		check("a good run deletes the key file", code == 0 and not key_file.exists())
		check("a good run prints no secret", not leaks(out, pem, ask))
	check("each sign-in has its own jti", len(jtis) == SIGNATURES)

	(method, path, headers, _), question = ask.calls
	exchange = ask.exchange()
	exchange.pop("assertion")
	check("the sign-in goes to the token route as JSON", (method, path, headers) == ("POST", "/v1/oauth/token", {"Content-Type": "application/json"}))
	check("the sign-in sends the server's fields", exchange == {"grant_type": "urn:ietf:params:oauth:grant-type:jwt-bearer", "federation_rule_id": RULE, "organization_id": ORGANIZATION})
	check("the token asks for the model", question == ("GET", "/v1/models/claude-haiku-5-5", {"Authorization": f"Bearer {TOKEN}", "anthropic-version": "2026-10-21"}, None))
	check("the secret holds exactly the three fields", [json.loads(value) for value in kept] == [{"organization_id": ORGANIZATION, "federation_rule_id": RULE, "private_key": pem}])

	for name, ask, says in (
		("a refused sign-in", Anthropic(sign_in=401), "https://platform.claude.com/keys/workload-identity?tab=history"),
		("a sign-in that fails", Anthropic(sign_in=500), "500"),
		("an answer with no token", Anthropic(access_token=None), "no token"),
		("a token that would break the header", Anthropic(access_token=f"{TOKEN}\n"), "no token"),
		("a token that ends too soon", Anthropic(expires_in=539), "too soon"),
		("a wider scope", Anthropic(scope="workspace:inference workspace:developer"), "wider scope"),
		("no scope", Anthropic(scope=None), "scope"),
		("a model that is not there", Anthropic(model=404), "404"),
		("no connection", Anthropic(down=True), "could not be reached"),
	):
		key_file.write_text(pem)
		code, kept, out = run("save", key_file, *IDS, ask=ask)
		check(f"save refuses {name} and says so", code == 1 and says in out and "can run again" in out)
		check(f"{name} saves nothing and keeps the key file", kept == [] and key_file.exists() and key_file.read_text() == pem)
		check(f"{name} prints no secret", ask.calls and not leaks(out, pem, ask))

	for organization, rule in ((ORGANIZATION[:-1], RULE), (f"{ORGANIZATION}\n", RULE), (ORGANIZATION, "fdrl_"), (ORGANIZATION, "fdrl_0 1"), (RULE, ORGANIZATION)):
		key_file.write_text(pem)
		ask = Anthropic()
		code, kept, _ = run("save", key_file, "--organization", organization, "--rule", rule, ask=ask)
		check(f"save refuses the ids {organization!r} and {rule!r}", code == 1 and kept == ask.calls == [] and key_file.exists())

	key_file.write_text(pem)
	ask = Anthropic()
	code, _, out = run("save", key_file, *IDS, ask=ask, keep=gh_fails)
	check("a secret that gh did not save keeps the key file", code == 1 and key_file.exists() and not leaks(out, pem, ask))
	for code in (0, 1):
		saved, arguments, value = saved_through_fake_gh(folder, pem, code)
		check(f"gh gets the secret through stdin alone, and its exit code {code} counts", saved == (code == 0) and value == pem and arguments == ["secret", "set", "ANTHROPIC_PHONE_SIGN_IN", "--repo", "kevinmyo-code/carwiz"])

	subprocess.run(["openssl", "genpkey", "-algorithm", "EC", "-pkeyopt", "ec_paramgen_curve:P-384", "-out", key_file], check=True, capture_output=True)
	ask = Anthropic()
	code, _, _ = run("save", key_file, *IDS, ask=ask)
	check("save refuses a key of another curve", code == 1 and ask.calls == [])


def main() -> int:
	failures = {}

	def check(name, ok):
		if not ok:
			failures[name] = True

	with tempfile.TemporaryDirectory() as folder:
		check_all(check, Path(folder))
	for name in failures:
		print(f"FAIL: {name}")
	print("anthropic_sign_in selftest: " + ("ok" if not failures else f"{len(failures)} failed"))
	return 1 if failures else 0


if __name__ == "__main__":
	sys.exit(main())
