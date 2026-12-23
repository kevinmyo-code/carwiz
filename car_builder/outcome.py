import json
import logging
import time
import urllib.error
import urllib.request
from collections.abc import Callable
from dataclasses import dataclass

from car_builder.passes import Signer

TRIES = 5
WAIT_SECONDS = 15
BUILD_DELETED = 410

log = logging.getLogger("car_builder")


@dataclass(frozen=True)
class Outcome:
    build_id: str
    seconds: int
    reason: str | None

    def body(self) -> bytes:
        state = "failed" if self.reason else "ready"
        return json.dumps({"build_id": self.build_id, "state": state, "reason": self.reason, "seconds": self.seconds}).encode()


@dataclass(frozen=True)
class Backend:
    url: str
    signer: Signer
    wait: Callable[[float], None] = time.sleep
    now: Callable[[], float] = time.time

    def tell(self, outcome: Outcome) -> bool:
        for tried in range(1, TRIES + 1):
            status = self.post(outcome.body())
            if status in (204, BUILD_DELETED):
                return status == 204
            log.warning("outcome try=%s status=%s", tried, status)
            if tried < TRIES:
                self.wait(WAIT_SECONDS * tried)
        raise RuntimeError("Otto's backend did not take the outcome")

    def post(self, body: bytes) -> int:
        sent_at = str(int(self.now()))
        headers = {
            "Content-Type": "application/json",
            "X-Otto-Sent-At": sent_at,
            "X-Otto-Signature": self.signer.sign("outcome", sent_at, body.decode()),
        }
        request = urllib.request.Request(f"{self.url}/car_build_outcomes", data=body, headers=headers, method="POST")
        try:
            with urllib.request.urlopen(request, timeout=30) as answer:
                return answer.status
        except urllib.error.HTTPError as error:
            return error.code
        except OSError:
            return 0
