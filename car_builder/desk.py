import json
import re
import time
from collections.abc import Awaitable, Callable
from dataclasses import dataclass

from car_builder.passes import Signer
from car_builder.shelf import PHOTO_BYTES, AlreadyStarted, Refused, Shelf

BUILD = re.compile(r"/builds/([A-Za-z0-9_-]{22})(?:/(start|photos/([a-z0-9.-]{1,20})))?")
PURPOSES = {"PUT": "photos", "POST": "photos", "GET": "car", "DELETE": "car"}
NOTHING_TO_READ = 1024


@dataclass(frozen=True)
class Answer:
    status: int
    body: bytes = b""
    kind: str = "application/json"

    @classmethod
    def saying(cls, status: int, **fields: object) -> "Answer":
        return cls(status, json.dumps(fields).encode())


class TooLarge(Exception):
    pass


@dataclass(frozen=True)
class Desk:
    signer: Signer
    shelf: Shelf
    hire: Callable[[str], None]
    save: Callable[[], None]
    look_again: Callable[[], None]
    now: Callable[[], float] = time.time

    async def __call__(self, scope: dict, receive: Callable[[], Awaitable[dict]], send: Callable[[dict], Awaitable[None]]) -> None:
        if scope["type"] != "http":
            return
        answer = await self.answer(scope, receive)
        headers = [(b"content-type", answer.kind.encode()), (b"content-length", str(len(answer.body)).encode()), (b"cache-control", b"no-store")]
        await send({"type": "http.response.start", "status": answer.status, "headers": headers})
        await send({"type": "http.response.body", "body": answer.body})

    async def answer(self, scope: dict, receive: Callable[[], Awaitable[dict]]) -> Answer:
        asked = BUILD.fullmatch(scope["path"])
        purpose = PURPOSES.get(scope["method"])
        if not asked or not purpose:
            return Answer.saying(404, error="no_such_place")
        build_id, step, photo = asked.groups()
        if not self.signer.lets_in(shown_pass(scope), purpose, build_id, self.now()):
            return Answer.saying(401, error="pass")
        try:
            body = await read_body(receive, PHOTO_BYTES if photo else NOTHING_TO_READ)
            return self.serve(scope["method"], build_id, step, photo, body)
        except TooLarge:
            return Answer.saying(413, error="too_large")
        except AlreadyStarted:
            return Answer.saying(409, error="already_started")
        except Refused as refused:
            return Answer.saying(400, error=str(refused))

    def serve(self, method: str, build_id: str, step: str | None, photo: str | None, body: bytes) -> Answer:
        match method, step:
            case "PUT", str() if photo:
                self.shelf.put(build_id, photo, body)
                return Answer(204)
            case "POST", "start":
                return self.start(build_id)
            case "GET", None:
                return self.hand_over(build_id)
            case "DELETE", None:
                self.shelf.drop(build_id)
                self.save()
                return Answer(204)
        return Answer.saying(404, error="no_such_place")

    def start(self, build_id: str) -> Answer:
        missing = self.shelf.start(build_id)
        if missing:
            return Answer.saying(409, error="photos_missing", missing=missing)
        try:
            self.save()
            self.hire(build_id)
        except Exception:
            self.shelf.unstart(build_id)
            self.save()
            raise
        return Answer(202)

    def hand_over(self, build_id: str) -> Answer:
        car = self.shelf.car_of(build_id)
        if not car.exists():
            self.look_again()
        if not car.exists():
            return Answer.saying(404, error="no_car")
        return Answer(200, car.read_bytes(), "application/zip")


def shown_pass(scope: dict) -> str:
    for name, value in scope["headers"]:
        if name == b"authorization":
            return value.decode("latin-1").removeprefix("Bearer ")
    return ""


async def read_body(receive: Callable[[], Awaitable[dict]], most: int) -> bytes:
    body = bytearray()
    more = True
    while more:
        message = await receive()
        if message["type"] == "http.disconnect":
            raise Refused("the phone hung up")
        body += message.get("body", b"")
        if len(body) > most:
            raise TooLarge
        more = message.get("more_body", False)
    return bytes(body)
