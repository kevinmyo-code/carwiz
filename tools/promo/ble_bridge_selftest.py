"""Self-test for ble_bridge.py: the relay between a phone's writes and a fake ELM327 on localhost, with no Bluetooth.

    python tools/promo/ble_bridge_selftest.py
"""

from __future__ import annotations

import asyncio
import sys
import threading

from ble_bridge import Relay

REPLY = b"014\r0:490201314654\r1:45573145473148\r2:46423331343135\r\r>"


async def fake_elm(reader: asyncio.StreamReader, writer: asyncio.StreamWriter) -> None:
    await reader.readuntil(b"\r")
    writer.write(REPLY)
    await writer.drain()
    writer.close()


async def relay_a_vin_read() -> tuple[list[bytes], str]:
    elm = await asyncio.start_server(fake_elm, "127.0.0.1", 0)
    pieces: list[bytes] = []
    relay = Relay(pieces.append, chunk=20, pace=0)
    await relay.connect("127.0.0.1", elm.sockets[0].getsockname()[1])
    phone = threading.Thread(target=lambda: [relay.from_phone(part) for part in (b"09", b"02\r")])
    phone.start()
    phone.join()
    try:
        await relay.to_phone()
    except SystemExit as ended:
        stop = str(ended)
    elm.close()
    return pieces, stop


def main() -> int:
    failures: list[str] = []
    pieces, stop = asyncio.run(relay_a_vin_read())
    if stop != "the simulated car closed its port":
        failures.append(f"the relay stopped with {stop!r}")
    if b"".join(pieces) != REPLY:
        failures.append(f"the phone got {b''.join(pieces)!r}, not the car's reply")
    if any(len(piece) > 20 for piece in pieces):
        failures.append(f"a notification is longer than the 20 byte chunk: {[len(piece) for piece in pieces]}")
    for failure in failures:
        print(f"FAIL {failure}")
    print("ble_bridge self-test: " + ("ok" if not failures else f"{len(failures)} failed"))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
