# Film Otto with a simulated car

This folder turns a Windows laptop into a fake Bluetooth OBD adapter that is plugged into a simulated car. The Otto app from Google Play connects to it as it connects to a real ELM327 adapter. Nothing on the phone changes.

Two programs run on the laptop:

- `./gradlew :androidApp:serveSimCar` runs the simulated car from the [call simulations](../sims/README.md) as an ELM327 on `127.0.0.1:35000`. It answers the same AT and OBD commands that the app sends, with echo, linefeeds and the `>` prompt as a real ELM327 frames them.
- `tools/promo/ble_bridge.py` is a Bluetooth LE peripheral with service `FFE0` and characteristic `FFE1`, the layout of a common ELM327 clone. It passes the phone's writes to the car's port and sends the car's replies back as notifications.

The car file `xj_lean_vacuum_leak.json` is a 2000 Jeep Cherokee Sport with the 4.0 L inline six, P0171 stored, and a freeze frame for P0171. An inline six has one bank, so it sets no P0174. Its VIN, `1J4FF48S0YL271828`, is made up, but its check digit is correct, and NHTSA vPIC decodes it as a 2000 Jeep Cherokee Sport 4x4 with a 4.0 L six. The car reports no odometer, as a 2000 Jeep does not, so Otto asks for the miles.

## Set up the laptop once

1. Install Python 3.12 from python.org. The `winrt` packages that `bless` needs have no wheels for newer versions.
2. In PowerShell, make a virtual environment outside the repository and install `bless`:

	```
	py -3.12 -m venv $HOME\otto-promo-venv
	& $HOME\otto-promo-venv\Scripts\python.exe -m pip install bless==0.3.0
	```

3. Rename the laptop so that its name contains `OBD`, such as `OBDII-PROMO`. Use **Settings > System > About > Rename this PC**, then restart. Windows advertises the computer's name, not the name the bridge asks for, and Otto connects on its own only to an adapter whose name contains `OBD`, `ELM`, `VLINK`, `VGATE`, `VEEPEAK`, `ICAR`, or `V020`. Rename the laptop back after the shoot.

## Run a take

1. Unplug the real adapter, or move it out of range, so that Otto cannot pick it.
2. In the repository folder, start the car in a PowerShell window that a helper can type in:

	```
	.\gradlew.bat :androidApp:serveSimCar --console=plain -q
	```

	It prints `ELM327 on 127.0.0.1:35000`, the VIN, and the stored codes.

3. In a second PowerShell window, start the bridge:

	```
	& $HOME\otto-promo-venv\Scripts\python.exe tools\promo\ble_bridge.py
	```

	It prints `advertising service FFE0`. When the phone connects, the car's window prints `adapter link opened`.

4. On the phone, ask Otto to connect to the adapter, or tap connect in the app.

The phone reads the VIN as a car that is not in its garage, so add it as a new car. Your own Jeep stays in the garage as a separate car.

## Make the car do things

The helper types in the car's window and presses Enter:

| Typed | What the car does |
| --- | --- |
| `rev`, or Enter alone | Ramps up for 3 seconds, holds 2,500 rpm for 20 seconds, and comes back to idle over 3 seconds. |
| `idle` | Stops a trace and goes back to the warm idle. |
| `reset` | Puts back the codes and the freeze frame after Otto clears them, for the next take. |

The car idles warm until a trace plays. When Otto runs its P0171 test, it needs 10 seconds of idle and then 10 seconds at the 2,500 rpm hold. Press Enter when Otto asks for the hold. Total fuel trim reads about +20 percent at idle. During the hold, the lean clears to about +3 percent. The app's verdict is a vacuum leak, and Otto adds what XJ owners report: injector O-rings, the crankcase vent hose, or the throttle body bellows.

When Otto clears the codes, the car reports none and its readiness monitors read incomplete, as a real car does after a clear.

## Use another car

Pass another file with `-Potto.car`, relative to the repository folder:

```
.\gradlew.bat :androidApp:serveSimCar --console=plain -q -Potto.car=tools/promo/my_car.json
```

A car file holds `about`, `car`, and `traces`. The `car` object is the same as a call simulation's `car`, which [the simulations readme](../sims/README.md#add-a-scenario) describes. Each trace is a list of `car_does` steps under the name that the helper types. A trace can change only values that the car's `live` holds.

- For a misfire, start from `car` in `tools/sims/scenarios/misfire_one_cylinder_test.json`, and change the code and the `misfire_counts` to cylinder 2 for P0302.
- For fuel delivery, such as the F-150 3.5 EcoBoost's rail pressure sensor, keep the hold's total trim above +10 percent, as `tools/sims/scenarios/lean_fuel_delivery_test.json` does.

`SimCarServerTest` checks that the Jeep's trace gives Otto's vacuum leak verdict. Add the same check for a new car before you film it.

## Fix a problem

- If the bridge stops with `no simulated car`, start the car first.
- If the bridge never prints `advertising`, the laptop's Bluetooth radio may lack the peripheral role. A USB Bluetooth 5 adapter that has the role works instead.
- If Otto finds no adapter, check the laptop's name in **Settings > System > About**.
- If replies arrive slowly, raise the notification size with `--chunk 180`. The default of 20 bytes fits every phone.

Nobody has run the bridge on Windows yet. The car server and the relay have tests, but the Bluetooth half needs a first try on the laptop before the shoot.
