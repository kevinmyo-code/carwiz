"""Signs a Bedrock request with the AWS CLI's login, so that a bench needs no Bedrock key.

The credentials stay in memory. They are never printed.
"""

from __future__ import annotations

import datetime
import hashlib
import hmac
import json
import os
import subprocess
import urllib.parse

ALGORITHM = "AWS4-HMAC-SHA256"
SERVICE = "bedrock"
MARGIN = datetime.timedelta(minutes=1)


def credentials(profile: str) -> dict:
    told = subprocess.run(["aws", "configure", "export-credentials", "--profile", profile],
                          capture_output=True, text=True, shell=os.name == "nt")
    if told.returncode:
        raise SystemExit(f"the AWS login of profile {profile} has run out. Run `aws login --profile {profile}`")
    return json.loads(told.stdout)


class Login:
    """The login's credentials, read again when they are about to run out."""

    def __init__(self, profile: str) -> None:
        self.profile, self.keys = profile, credentials(profile)

    def fresh(self) -> dict:
        ends = self.keys.get("Expiration")
        if ends and datetime.datetime.fromisoformat(ends) - datetime.datetime.now(datetime.timezone.utc) < MARGIN:
            self.keys = credentials(self.profile)
        return self.keys


def signed(keys: dict, region: str, host: str, path: str, body: bytes, now: datetime.datetime | None = None) -> dict[str, str]:
    """The headers that sign a POST of the body to the path, with Signature Version 4."""
    stamp = (now or datetime.datetime.now(datetime.timezone.utc)).strftime("%Y%m%dT%H%M%SZ")
    headers = {"host": host, "x-amz-date": stamp}
    if keys.get("SessionToken"):
        headers["x-amz-security-token"] = keys["SessionToken"]
    names = ";".join(sorted(headers))
    lines = [f"{name}:{headers[name]}" for name in sorted(headers)]
    canonical = "\n".join(["POST", urllib.parse.quote(path), "", *lines, "", names, hashlib.sha256(body).hexdigest()])
    scope = f"{stamp[:8]}/{region}/{SERVICE}/aws4_request"
    text = "\n".join([ALGORITHM, stamp, scope, hashlib.sha256(canonical.encode()).hexdigest()])
    key = ("AWS4" + keys["SecretAccessKey"]).encode()
    for part in scope.split("/"):
        key = hmac.new(key, part.encode(), hashlib.sha256).digest()
    signature = hmac.new(key, text.encode(), hashlib.sha256).hexdigest()
    headers["authorization"] = f"{ALGORITHM} Credential={keys['AccessKeyId']}/{scope}, SignedHeaders={names}, Signature={signature}"
    del headers["host"]
    return headers
