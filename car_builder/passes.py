import base64
import hashlib
import hmac
import re
from dataclasses import dataclass

SECRET = re.compile(r"[0-9a-f]{64}", re.IGNORECASE)
UNTIL = re.compile(r"[0-9]{1,12}")


@dataclass(frozen=True)
class Signer:
    key: bytes

    @classmethod
    def of(cls, secret: str) -> "Signer":
        if not SECRET.fullmatch(secret):
            raise ValueError("CAR_BUILDER_SECRET must be 64 hex characters")
        return cls(bytes.fromhex(secret))

    def sign(self, *parts: object) -> str:
        message = "\n".join(str(part) for part in parts).encode()
        return base64.urlsafe_b64encode(hmac.digest(self.key, message, hashlib.sha256)).decode().rstrip("=")

    def lets_in(self, shown: str, purpose: str, build_id: str, now: float) -> bool:
        until, _, signature = shown.partition(".")
        if not UNTIL.fullmatch(until) or now >= int(until):
            return False
        return hmac.compare_digest(signature.encode(), self.sign("pass", purpose, build_id, until).encode())
