import json
import tempfile
import threading
import unittest
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path

from car_builder.failures import BuildFailed, Reason, Stage
from car_builder.outcome import TRIES, Backend, Outcome
from car_builder.passes import Signer
from car_builder.shelf import Shelf
from car_builder.workshop import Workshop

BUILD = "a" * 22
NOW = 1_766_500_000


class PretendBuilder:
    def __init__(self, reason: Reason | None = None) -> None:
        self.reason = reason

    def build(self, photos: Path, car_zip: Path) -> None:
        if self.reason:
            raise BuildFailed(Stage.MASKS, self.reason, "detail")
        car_zip.write_bytes((photos / "low-000.jpg").read_bytes())


class WorkshopSelftest(unittest.TestCase):
    def setUp(self) -> None:
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.shelf = Shelf(Path(folder.name))
        self.shelf.put(BUILD, "low-000.jpg", b"\xff\xd8\xff")
        self.told: list[Outcome] = []

    def work(self, builder: PretendBuilder, wanted: bool = True) -> None:
        def tell(outcome: Outcome) -> bool:
            self.assertFalse(self.shelf.photos_of(BUILD).exists())
            self.told.append(outcome)
            return wanted

        Workshop(self.shelf, builder, lambda: None, tell).work(BUILD)

    def files_left(self) -> list[Path]:
        return [path for path in self.shelf.place(BUILD).rglob("*") if path.is_file()]

    def test_a_finished_car_waits_and_its_photos_are_gone(self) -> None:
        self.work(PretendBuilder())
        self.assertEqual(self.told, [Outcome(BUILD, 0, None)])
        self.assertEqual(self.shelf.car_of(BUILD).read_bytes(), b"\xff\xd8\xff")

    def test_a_failed_build_leaves_nothing_behind(self) -> None:
        self.work(PretendBuilder(Reason.NO_CAR_FOUND))
        self.assertEqual(self.told, [Outcome(BUILD, 0, "no_car_found")])
        self.assertEqual(self.files_left(), [])

    def test_a_car_that_nobody_owns_any_more_is_dropped(self) -> None:
        self.work(PretendBuilder(), wanted=False)
        self.assertEqual(self.files_left(), [])


class BackendSelftest(unittest.TestCase):
    def setUp(self) -> None:
        self.answers: list[int] = []
        self.heard: list[tuple[str, dict, bytes]] = []
        selftest = self

        class Handler(BaseHTTPRequestHandler):
            def do_POST(self) -> None:
                selftest.heard.append((self.path, dict(self.headers), self.rfile.read(int(self.headers["Content-Length"]))))
                self.send_response(selftest.answers.pop(0))
                self.end_headers()

            def log_message(self, *_: object) -> None:
                pass

        server = HTTPServer(("127.0.0.1", 0), Handler)
        threading.Thread(target=server.serve_forever, daemon=True).start()
        self.addCleanup(server.server_close)
        self.addCleanup(server.shutdown)
        self.waits: list[float] = []
        self.signer = Signer.of("ab" * 32)
        self.backend = Backend(f"http://127.0.0.1:{server.server_port}", self.signer, self.waits.append, lambda: NOW)

    def test_it_signs_what_it_sends_and_tries_again(self) -> None:
        self.answers = [503, 204]
        self.assertTrue(self.backend.tell(Outcome(BUILD, 1500, None)))
        path, headers, body = self.heard[-1]
        self.assertEqual(path, "/car_build_outcomes")
        self.assertEqual(json.loads(body), {"build_id": BUILD, "state": "ready", "reason": None, "seconds": 1500})
        self.assertEqual(headers["X-Otto-Signature"], self.signer.sign("outcome", headers["X-Otto-Sent-At"], body.decode()))
        self.assertEqual(len(self.waits), 1)

    def test_a_deleted_build_is_not_wanted(self) -> None:
        self.answers = [410]
        self.assertFalse(self.backend.tell(Outcome(BUILD, 9, "no_car_found")))

    def test_it_gives_up_loudly(self) -> None:
        self.answers = [500] * TRIES
        with self.assertRaises(RuntimeError):
            self.backend.tell(Outcome(BUILD, 9, None))


class SignerSelftest(unittest.TestCase):
    def test_a_short_secret_is_refused(self) -> None:
        with self.assertRaises(ValueError):
            Signer.of("ab")


if __name__ == "__main__":
    unittest.main()
