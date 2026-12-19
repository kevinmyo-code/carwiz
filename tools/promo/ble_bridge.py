"""Make this computer look like a Bluetooth LE OBD adapter, and relay its bytes to the simulated car's ELM327.

    ./gradlew :androidApp:serveSimCar                 # first, in another terminal: the car on 127.0.0.1:35000
    python tools/promo/ble_bridge.py                  # then this: a BLE peripheral with service FFE0

The peripheral has one characteristic, FFE1, with notify, write and write without response, the layout of an
HM-10 style ELM327 clone. Each write from the phone goes to the car's TCP port as it came. Each reply from the car
goes back to the phone as notifications of at most --chunk bytes, --pace seconds apart. Windows advertises the
computer's own Bluetooth name, so the phone sees the adapter under that name. See tools/promo/README.md.
"""

from __future__ import annotations

import argparse
import asyncio
import sys
from typing import Callable

SERVICE = "0000ffe0-0000-1000-8000-00805f9b34fb"
SERIAL = "0000ffe1-0000-1000-8000-00805f9b34fb"
READ_SIZE = 1024


def chunks(data: bytes, size: int) -> list[bytes]:
    return [data[start:start + size] for start in range(0, len(data), size)]


class Relay:
    def __init__(self, notify: Callable[[bytes], None], chunk: int, pace: float):
        self.notify = notify
        self.chunk = chunk
        self.pace = pace
        self.loop: asyncio.AbstractEventLoop | None = None
        self.reader: asyncio.StreamReader | None = None
        self.writer: asyncio.StreamWriter | None = None

    async def connect(self, host: str, port: int) -> None:
        self.loop = asyncio.get_running_loop()
        try:
            self.reader, self.writer = await asyncio.open_connection(host, port)
        except OSError as refused:
            raise SystemExit(f"no simulated car at {host}:{port} ({refused}). Start ./gradlew :androidApp:serveSimCar first.")

    def from_phone(self, data: bytes) -> None:
        self.loop.call_soon_threadsafe(self.writer.write, bytes(data))

    async def to_phone(self) -> None:
        while True:
            data = await self.reader.read(READ_SIZE)
            if not data:
                raise SystemExit("the simulated car closed its port")
            for piece in chunks(data, self.chunk):
                self.notify(piece)
                await asyncio.sleep(self.pace)


async def serve(args: argparse.Namespace) -> None:
    from bless import BlessServer, GATTAttributePermissions, GATTCharacteristicProperties

    peripheral = BlessServer(name=args.name, loop=asyncio.get_running_loop())

    def notify(piece: bytes) -> None:
        peripheral.get_characteristic(SERIAL).value = bytearray(piece)
        peripheral.update_value(SERVICE, SERIAL)

    relay = Relay(notify, args.chunk, args.pace)
    await relay.connect(args.host, args.port)
    peripheral.write_request_func = lambda characteristic, value, **_: relay.from_phone(value)
    properties = (GATTCharacteristicProperties.notify | GATTCharacteristicProperties.write
                  | GATTCharacteristicProperties.write_without_response)
    permissions = GATTAttributePermissions.readable | GATTAttributePermissions.writeable
    await peripheral.add_new_service(SERVICE)
    await peripheral.add_new_characteristic(SERVICE, SERIAL, properties, None, permissions)
    await peripheral.start()
    print(f"advertising service FFE0, relaying to {args.host}:{args.port}. Ctrl+C stops it.")
    try:
        await relay.to_phone()
    finally:
        await peripheral.stop()


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=35000)
    parser.add_argument("--name", default="OBDII", help="the name to advertise where the platform allows it; Windows uses the computer's name")
    parser.add_argument("--chunk", type=int, default=20, help="bytes per notification; 20 fits the smallest BLE MTU")
    parser.add_argument("--pace", type=float, default=0.005, help="seconds between notifications")
    try:
        asyncio.run(serve(parser.parse_args()))
    except KeyboardInterrupt:
        sys.exit(0)


if __name__ == "__main__":
    main()
