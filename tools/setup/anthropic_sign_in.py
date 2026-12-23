from __future__ import annotations

import argparse
import base64
import hashlib
import http.client
import json
import re
import shutil
import subprocess
import sys
import time
import uuid
from pathlib import Path

CLAIMS = {"iss": "https://otto.kevinwin.dev", "sub": "otto-phone", "aud": "https://api.anthropic.com"}
SCOPE = "workspace:inference"
LIFETIME_S = 600
SHORTEST_LIFETIME_S = 540
MODEL = "claude-haiku-5-5"
HISTORY = "https://platform.claude.com/keys/workload-identity?tab=history"
ISSUER_NAME = "otto-server"
SECRET = "ANTHROPIC_PHONE_SIGN_IN"
ORGANIZATION_ID = re.compile(r"[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}")
RULE_ID = re.compile(r"fdrl_\S+", re.ASCII)
TOKEN = re.compile(r"[!-~]+")
P256_PUBLIC_KEY_START = bytes.fromhex("3059301306072a8648ce3d020106082a8648ce3d03010703420004")


class Refused(Exception):
	pass


def require(holds: object, trouble: str) -> None:
	if not holds:
		raise Refused(trouble)


def run(command: list[str], trouble: str, data: bytes = b"") -> bytes:
	try:
		return subprocess.run(command, input=data, capture_output=True, check=True).stdout
	except FileNotFoundError:
		raise Refused(f"{command[0]} is not on the PATH.") from None
	except (OSError, subprocess.CalledProcessError):
		raise Refused(trouble) from None


def ask_anthropic(method: str, path: str, headers: dict, body: bytes | None = None) -> tuple[int, bytes]:
	connection = http.client.HTTPSConnection("api.anthropic.com", timeout=30)
	connection.request(method, path, body, {"User-Agent": "python", **headers})
	answer = connection.getresponse()
	return answer.status, answer.read()


def save_secret(value: str) -> None:
	run([shutil.which("gh") or "gh", "secret", "set", SECRET, "--repo", "kevinmyo-code/carwiz"], "gh did not save the secret, and `gh auth status` shows if you are signed in.", value.encode())


def base64url(data: bytes) -> str:
	return base64.urlsafe_b64encode(data).rstrip(b"=").decode()


def compact(value: dict) -> str:
	return json.dumps(value, separators=(",", ":"))


def public_key(key_file: Path) -> dict:
	der = run(["openssl", "pkey", "-in", str(key_file), "-pubout", "-outform", "DER"], f"openssl could not read a private key in {key_file}.")
	require(der.startswith(P256_PUBLIC_KEY_START), f"The key in {key_file} is not a P-256 key.")
	key = {"crv": "P-256", "kty": "EC", "x": base64url(der[-64:-32]), "y": base64url(der[-32:])}
	return {**key, "kid": base64url(hashlib.sha256(compact(key).encode()).digest()), "use": "sig", "alg": "ES256"}


def raw_signature(der: bytes) -> bytes:
	r_end = 4 + der[3]
	return b"".join(int.from_bytes(number, "big").to_bytes(32, "big") for number in (der[4:r_end], der[r_end + 2 :]))


def assertion(key_file: Path) -> str:
	now = int(time.time())
	header = {"alg": "ES256", "kid": public_key(key_file)["kid"]}
	claims = {**CLAIMS, "iat": now, "exp": now + LIFETIME_S, "jti": str(uuid.uuid4())}
	signed = ".".join(base64url(compact(part).encode()) for part in (header, claims))
	der = run(["openssl", "dgst", "-sha256", "-sign", str(key_file)], "openssl could not sign with the key.", signed.encode())
	return f"{signed}.{base64url(raw_signature(der))}"


def answer_of(ask, *request) -> tuple[int, dict]:
	try:
		status, body = ask(*request)
	except (OSError, http.client.HTTPException):
		raise Refused("Anthropic could not be reached.") from None
	try:
		answer = json.loads(body)
	except ValueError:
		answer = None
	return status, answer if isinstance(answer, dict) else {}


def phone_token(key_file: Path, organization: str, rule: str, ask) -> str:
	exchange = {"grant_type": "urn:ietf:params:oauth:grant-type:jwt-bearer", "assertion": assertion(key_file), "federation_rule_id": rule, "organization_id": organization}
	status, answer = answer_of(ask, "POST", "/v1/oauth/token", {"Content-Type": "application/json"}, compact(exchange).encode())
	require(status != 401, f"Anthropic refused the sign-in, and only {HISTORY} says why.")
	require(status == 200, f"Anthropic answered the sign-in with {status}.")
	token, lasts = answer.get("access_token"), answer.get("expires_in")
	require(isinstance(token, str) and TOKEN.fullmatch(token), "Anthropic answered the sign-in with no token.")
	require(isinstance(lasts, (int, float)) and lasts >= SHORTEST_LIFETIME_S, f"The token ends too soon, so set the rule's token lifetime to {LIFETIME_S} in the Console.")
	require(answer.get("scope") == SCOPE, f"The token's scope is not exactly {SCOPE}, and a wider scope would let a phone manage files and agents, so set only that scope on the rule in the Console.")
	return token


def make(key_file: Path) -> None:
	require(not key_file.exists(), f"{key_file} exists, so pick another path.")
	require(not any((folder / ".git").exists() for folder in key_file.parents), f"{key_file} is inside a git repository, so pick a path outside any repository.")
	run(["openssl", "genpkey", "-algorithm", "EC", "-pkeyopt", "ec_paramgen_curve:P-256", "-out", str(key_file)], f"openssl could not make a key at {key_file}.")
	keys = compact([public_key(key_file)])
	for step, values in (
		("In the Anthropic Console, open Workload identity, choose Register issuer", (("Name", ISSUER_NAME), ("Issuer URL", CLAIMS["iss"]), ("Inline keys", keys))),
		("Then choose Connect workload, Registered issuer", (("Subject", CLAIMS["sub"]), ("Scope", SCOPE), ("Token lifetime", f"{LIFETIME_S // 60} minutes"))),
	):
		print(f"{step}, and enter:")
		for name, value in values:
			print(f"{name}: {value}")


def save(key_file: Path, organization: str, rule: str, ask, keep) -> None:
	require(ORGANIZATION_ID.fullmatch(organization), "The organization id must be a UUID.")
	require(RULE_ID.fullmatch(rule), "The rule id must start with fdrl_ and hold no space.")
	token = phone_token(key_file, organization, rule, ask)
	status, _ = answer_of(ask, "GET", f"/v1/models/{MODEL}", {"Authorization": f"Bearer {token}", "anthropic-version": "2026-10-21"})
	require(status == 200, f"The sign-in works, but Anthropic answered {status} when asked for {MODEL}.")
	keep(compact({"organization_id": organization, "federation_rule_id": rule, "private_key": key_file.read_text()}))
	try:
		key_file.unlink()
	except OSError:
		raise Refused(f"The secret is saved, but {key_file} could not be deleted.") from None
	print(f"The secret {SECRET} is saved and the key file is deleted. It goes live with the next backend deploy.")


def main(argv: list[str], ask=ask_anthropic, keep=save_secret) -> int:
	parser = argparse.ArgumentParser(description="Make the key with which Otto's server signs in to Anthropic, and save it as a GitHub secret.")
	commands = parser.add_subparsers(dest="command", required=True)
	for name, about in (("make", "make the key and print what the Anthropic Console needs"), ("save", "try the key, save it as the GitHub secret, and delete the file")):
		commands.add_parser(name, help=about).add_argument("key_file", type=lambda path: Path(path).resolve())
	commands.choices["save"].add_argument("--organization", required=True, help="the organization id, a UUID")
	commands.choices["save"].add_argument("--rule", required=True, help="the federation rule id, which starts with fdrl_")
	args = parser.parse_args(argv)
	try:
		if args.command == "make":
			make(args.key_file)
		else:
			save(args.key_file, args.organization, args.rule, ask, keep)
	except Refused as refusal:
		advice = " Nothing was deleted, and the same command can run again." if args.command == "save" else ""
		print(f"{refusal}{advice}", file=sys.stderr)
		return 1
	return 0


if __name__ == "__main__":
	sys.exit(main(sys.argv[1:]))
