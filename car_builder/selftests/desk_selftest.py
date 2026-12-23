import asyncio
import json
import os
import tempfile
import unittest
from dataclasses import replace
from pathlib import Path

from car_builder.desk import Desk
from car_builder.passes import Signer
from car_builder.selftests.pretend_car import FULL_WALK
from car_builder.shelf import CAR_KEPT_SECONDS, PHOTO_BYTES, PHOTOS_KEPT_SECONDS, Shelf
from car_builder.walk import WALK_JSON

NOW = 1_766_500_000
BUILD = "a" * 22
JPEG = b"\xff\xd8\xff photo"
SHOTS = FULL_WALK.shots[:3]
WALK = json.dumps(
    {"version": 1, "frame": {"width": 4, "height": 3, "focalPx": None}, "shots": [{"ring": shot.ring, "slot": shot.slot, "file": shot.file} for shot in SHOTS]}
).encode()


class DeskSelftest(unittest.TestCase):
    def setUp(self) -> None:
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.signer = Signer.of("ab" * 32)
        self.shelf = Shelf(Path(folder.name))
        self.hired: list[str] = []
        self.saves = 0
        self.desk = Desk(self.signer, self.shelf, self.hired.append, self.save, lambda: None, lambda: NOW)

    def save(self) -> None:
        self.saves += 1

    def shown(self, purpose: str, build: str = BUILD, until: int = NOW + 60) -> str:
        return f"{until}.{self.signer.sign('pass', purpose, build, until)}"

    def ask(self, method: str, path: str, body: bytes = b"", shown: str | None = None) -> tuple[int, bytes]:
        purpose = "photos" if method in ("PUT", "POST") else "car"
        headers = [(b"authorization", f"Bearer {self.shown(purpose) if shown is None else shown}".encode())]
        pieces = [{"type": "http.request", "body": body[:5], "more_body": True}, {"type": "http.request", "body": body[5:]}]
        sent: list[dict] = []

        async def receive() -> dict:
            return pieces.pop(0)

        async def send(message: dict) -> None:
            sent.append(message)

        asyncio.run(self.desk({"type": "http", "method": method, "path": path, "headers": headers}, receive, send))
        return sent[0]["status"], sent[1]["body"]

    def send_walk(self) -> None:
        for name, content in [(WALK_JSON, WALK), *((shot.file, JPEG) for shot in SHOTS)]:
            self.assertEqual(self.ask("PUT", f"/builds/{BUILD}/photos/{name}", content), (204, b""))

    def test_a_full_walk_starts_one_build(self) -> None:
        self.send_walk()
        self.assertEqual(self.ask("POST", f"/builds/{BUILD}/start")[0], 202)
        self.assertEqual(self.ask("POST", f"/builds/{BUILD}/start")[0], 409)
        self.assertEqual(self.ask("PUT", f"/builds/{BUILD}/photos/{SHOTS[0].file}", JPEG)[0], 409)
        self.assertEqual((self.hired, self.saves), ([BUILD], 1))
        self.assertEqual((self.shelf.photos_of(BUILD) / SHOTS[0].file).read_bytes(), JPEG)

    def test_one_build_starts_on_a_pass_also_when_its_files_are_gone(self) -> None:
        shown = self.shown("photos")
        self.send_walk()
        self.assertEqual(self.ask("POST", f"/builds/{BUILD}/start", shown=shown)[0], 202)
        self.shelf.drop(BUILD)
        self.assertEqual(self.ask("PUT", f"/builds/{BUILD}/photos/{WALK_JSON}", WALK, shown)[0], 409)
        self.assertEqual(self.ask("POST", f"/builds/{BUILD}/start", shown=shown)[0], 409)
        self.assertEqual(self.hired, [BUILD])

    def test_a_start_that_modal_refused_can_be_tried_again(self) -> None:
        self.send_walk()
        refusals = [RuntimeError("Modal took no job")]

        def hire(build: str) -> None:
            if refusals:
                raise refusals.pop()
            self.hired.append(build)

        self.desk = replace(self.desk, hire=hire)
        with self.assertRaises(RuntimeError):
            self.ask("POST", f"/builds/{BUILD}/start")
        self.assertEqual(self.ask("POST", f"/builds/{BUILD}/start")[0], 202)
        self.assertEqual(self.hired, [BUILD])

    def test_a_start_names_the_photos_that_did_not_arrive(self) -> None:
        self.assertEqual(json.loads(self.ask("POST", f"/builds/{BUILD}/start")[1])["missing"], [WALK_JSON])
        self.ask("PUT", f"/builds/{BUILD}/photos/{WALK_JSON}", WALK)
        self.ask("PUT", f"/builds/{BUILD}/photos/{SHOTS[1].file}", JPEG)
        status, body = self.ask("POST", f"/builds/{BUILD}/start")
        self.assertEqual((status, json.loads(body)["missing"]), (409, [SHOTS[0].file, SHOTS[2].file]))
        self.assertEqual(self.hired, [])

    def test_a_pass_opens_one_build_for_one_purpose_until_it_expires(self) -> None:
        path = f"/builds/{BUILD}/photos/{WALK_JSON}"
        for shown in ("", "x.y", self.shown("car"), self.shown("photos", "b" * 22), self.shown("photos", until=NOW), f"{NOW + 99}.{self.shown('photos').split('.')[1]}"):
            with self.subTest(shown):
                self.assertEqual(self.ask("PUT", path, WALK, shown)[0], 401)
        self.assertFalse(self.shelf.place(BUILD).exists())

    def test_only_photos_of_the_walk_are_taken(self) -> None:
        for name, content, status in (
            ("low-036.jpg", JPEG, 400),
            ("..", JPEG, 400),
            ("low-000.jpg", b"GIF89a", 400),
            ("low-000.jpg", JPEG + bytes(PHOTO_BYTES), 413),
            ("a/b.jpg", JPEG, 404),
        ):
            with self.subTest(name):
                self.assertEqual(self.ask("PUT", f"/builds/{BUILD}/photos/{name}", content)[0], status)

    def test_a_damaged_walk_is_refused(self) -> None:
        self.ask("PUT", f"/builds/{BUILD}/photos/{WALK_JSON}", b"{}")
        self.assertEqual(self.ask("POST", f"/builds/{BUILD}/start")[0], 400)

    def test_the_phone_takes_the_car_and_then_it_is_gone(self) -> None:
        self.assertEqual(self.ask("GET", f"/builds/{BUILD}")[0], 404)
        self.shelf.place(BUILD).mkdir()
        self.shelf.car_of(BUILD).write_bytes(b"zip")
        self.assertEqual(self.ask("GET", f"/builds/{BUILD}"), (200, b"zip"))
        self.assertEqual(self.ask("DELETE", f"/builds/{BUILD}")[0], 204)
        self.assertEqual(self.ask("GET", f"/builds/{BUILD}")[0], 404)

    def test_the_sweep_drops_photos_after_a_day_and_cars_after_a_week(self) -> None:
        for build, age, car in (("p" * 22, PHOTOS_KEPT_SECONDS, False), ("c" * 22, CAR_KEPT_SECONDS, True), ("k" * 22, PHOTOS_KEPT_SECONDS, True)):
            place = self.shelf.place(build)
            place.mkdir()
            if car:
                self.shelf.car_of(build).touch()
            os.utime(place, (NOW - age - 1, NOW - age - 1))
        self.assertEqual(self.shelf.sweep(NOW), 2)
        self.assertEqual([place.name for place in self.shelf.root.iterdir()], ["k" * 22])


if __name__ == "__main__":
    unittest.main()
