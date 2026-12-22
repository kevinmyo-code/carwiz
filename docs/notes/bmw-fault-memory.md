# Reading the BMW engine computer's own fault codes

BMW bulletins name BMW's own fault codes, such as 2A82 on an E90 or 130104 on an F10. Generic OBD shows only P codes, so a generic scan hides the codes that the bulletins ask for. Since 2026-12-20, a scan of a BMW also asks the engine computer, the DME, for its own fault memory, and Otto hears those codes on a call. This note says which cars and adapters can do that, how the read works, and what is still unverified. No real car has run this read yet.

## Which cars and adapters can do it

An ELM327 adapter reaches the DME only over D-CAN, BMW's diagnostic CAN bus on the OBD plug. The [EdiabasLib adapter notes](https://uholeschak.github.io/ediabaslib/docs/AdapterTypes.html) list a plain ELM327 as "D-CAN only". They recommend ELM327 chips at version 1.4b, 1.5, or 2.1, and they say that many ARM clones do not work.

| Cars | DME read with an ELM327 |
| --- | --- |
| E8x, E9x, E6x, and E7x built from March 2007 | Yes, over D-CAN |
| All F-series and G-series cars | Yes, over D-CAN |
| E36, E46, and E-series cars built before March 2007 | No. These cars use K-line and BMW's DS2 or KWP protocols, which a plain ELM327 cannot speak. They need a K+DCAN cable. |

The scan asks only when both of these hold:

- The VIN's maker code is one of BMW's car codes in vPIC: WBA, WBS, WBX, WBY, WB5, 4US, 5UM, 5UX, 5YM, 3MW, 3MF, and WAP (Alpina). The table is `BMW_CAR_MAKERS` in `shared/obd/.../BmwVins.kt`. It leaves out the motorcycle codes, MINI (WMW and WMZ), and WZ1, which vPIC lists under BMW AG and which the Toyota GR Supra uses. Those cars may have a BMW DME at the same address, but the meanings table below is for BMW engines.
- The car answered generic OBD on 11-bit CAN at 500 kbaud (ELM327 protocol 6).

## How the read works

`bmwEngineFaults` in `shared/obd/.../BmwFaultRead.kt` runs at the end of the scan, after every generic read. It holds the adapter for the whole read, so a live value sampled during a call cannot go out with BMW addressing.

BMW's diagnostic CAN uses extended addressing. The tester sends on CAN id 0x6F1, and the first data byte names the target computer. The DME is 0x12. It answers on CAN id 0x612, with 0xF1, the tester, as the first data byte. Sources: [the BMW CAN notes on The Secret Ingredient](https://thesecretingredient.neocities.org/bmw) and [Quantex Lab's ELM327 notes](https://www.quantexlab.com/en/develop/elm327.html).

The read sends these ELM327 commands in order:

1. `ATSH6F1`, `ATCEA12`, `ATCRA612`, `ATFCSH6F1`, `ATFCSD12300000`, `ATFCSM1`, and `ATAL`. They set the header, the extended address, the receive filter, and the flow control frames that the adapter sends to the DME. If the adapter refuses any of them, the read stops with `AdapterCannotAddress`.
2. `1802FFFF`, KWP2000 ReadDTCByStatus, which the E-series DMEs such as the MSV70 and MSV80 answer. The [MSS70 SGBD notes](https://emdzej.github.io/ediabasx-docs-sgbd/sgbd/MSS70) show that BMW's own fault read, FS_LESEN, is KWP2000 service 0x18. A positive reply is `58`, a count, and then 3 bytes for each fault: 2 code bytes and 1 status byte. Code bytes 2A 82 give code 2A82.
3. `19020C`, UDS ReadDTCInformation for confirmed and pending faults, which the F-series and G-series DMEs answer. The scan sends it when the DME refuses KWP with a negative reply, such as `7F 18 11`, or stays silent. A positive reply is `59 02`, the availability mask, and then 4 bytes for each fault: 3 code bytes and 1 status byte. Code bytes 13 01 04 give code 130104.
4. `ATSH7DF`, `ATCEA`, `ATCRA`, `ATFCSM0`, and `ATNL`. They restore normal OBD addressing. The read sends them every time, also after a refusal, a failure, or a cancelled scan.

The result is `CarScan.bmwEngine`, a `Reading<BmwFaults>`. It is null when the scan did not ask. It never reads as an empty list when the DME did not answer:

| Result | Meaning |
| --- | --- |
| `BmwFaults.Read` | The faults the DME gave, maybe none, and whether they came over KWP2000 or UDS. |
| `BmwFaults.AdapterCannotAddress` | The adapter refused an extended addressing command. |
| `BmwFaults.DmeSilent` | Nothing answered on D-CAN. The car is most likely an older K-line car. |
| `BmwFaults.DmeRefused` | The DME answered but refused both requests. |
| `Reading.NotRead` | The reply was garbled, timed out, or was an adapter error. |

The garage saves the result with the scan. A scan saved before this change loads with no BMW read.

## What Otto hears

`BmwCodeFacts` in `shared/voice` adds a line after the generic codes, for the user's own car and for a guest car. Each code carries its meaning when `BmwCodeMeanings` in `shared/garage/.../playbook/BmwCodeMeanings.kt` has it. The meanings, in our own words, are in `BmwCodeTexts.kt`. They hold only the codes that BMW bulletins on NHTSA name.

One code can be in more than one bulletin. SI B12 14 12 names 130108 for loose bolts on older sixes, and SI B12 08 18 names it for a software error on the B46 and B58. So each bulletin lists the cars it covers, and the lookup takes the car:

- When one or more bulletins cover the car, Otto hears what each of them found.
- When none covers the car, Otto hears the meaning and the bulletin numbers, and he is told not to say what those bulletins found. The same holds for a car whose details are unknown.

Four codes break the second rule. BMW uses 2D55, 2D60, 2D61, and 191C02 for other faults on engines that these bulletins leave out. [The 2010 335i manual](https://charm.li/BMW/2010/335i%20Sedan%20%28E90%29%20L6-3.0L%20Turbo%20%28N54%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Manufacturer%20Code%20Charts/2D61/) gives 2D61 as a throttle check, for example. So Otto treats them as unlisted unless a bulletin covers the car. On a car that SI B12 14 12 covers, 2D55 carries two meanings, because [the 2010 328i manual](https://charm.li/BMW/2010/328i%20Sedan%20%28E90%29%20L6-3.0L%20%28N52K%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Manufacturer%20Code%20Charts/2D55/) calls it a fault inside the engine computer.

`BmwSixBulletins.kt` holds the bulletins for the older sixes:

| Bulletin | NHTSA id | Codes | Finding |
| --- | --- | --- | --- |
| SI B12 14 12, October 2014 | 10149287 | 2A7A, 2A7C, 2A82, 2A87, 2D54, 2D55, 2D5A, 2D5B, 2D60, 2D61, 2D9F, 2DA1, 300C to 300F, and on F-series cars 130104, 130108, 130304, 130308, 130E11, 130F11, 164020, 164021, 164030, and 164031 | VANOS gear bolts loosen or break on N51, N52, and N55 sixes built from September 2009 to as late as April 2012. |
| SI B11 02 08, 2020 | 10181214 | 2A82, 2A87, 130108, 130308 | Too little oil pressure reaches the intake VANOS unit on N51, N52, and N54 sixes built from March 2005 to January 2010. BMW checks the insert in the oil filter cap, then replaces both VANOS solenoids. |
| SI B11 06 16, May 2016 | 10151300 | 2A37, 2A47, and on the F10 and F25 134E08 | Oil leaks past the Valvetronic sensor gasket into the sensor plug or the DME plug on N51 and N52 sixes. |
| SI B01 05 11, March 2016 | 10151160 | 2A17, 2B3A, 2B3B, 2B3C, and 2B3D | The fuel tank leak check pump (DMTL) can fail on 2007 to 2009 X5 3.0si and xDrive30i cars. The warranty of 10 years has run out. |

The two VANOS bulletins disagree on 2A87. SI B12 14 12 lists it with the intake side. SI B11 02 08 is newer and lists it as the exhaust side, next to 2A82 for the intake side, so Otto calls 2A87 the exhaust side.

`BmwBSeriesBulletins.kt` holds the bulletins for the B46, B48, and B58:

| Bulletin | NHTSA id | Codes | Finding |
| --- | --- | --- | --- |
| SI B01 03 24, SI B01 04 19, SI B01 04 24, SI B01 01 26, SI B01 14 25, SI B01 13 25, SI B01 02 24 | 11035497, 11008102, 11009011, 11032729, 11032734, 11024201, 11000578 | 118001, 118401, 190F08, 191C02, 195014 | The purge valve develops faults with age. The warranty is 15 years or 150,000 miles. |
| SI B13 04 20 | 10176363 | 118001, 118401, 191C02, 195014 | The purge valve breaks inside. |
| SI B16 03 22 | 10227547 | 190F08, 191C02 | A vent line in the fuel tank comes loose on the X3 and X4. |
| SI B01 14 23 | 10245365 | 140601, 140610 | The diaphragm in the crankcase vent valve splits on the first B58. The warranty is 15 years or 150,000 miles. |
| SI B16 04 17 | 10146755 | 190302, 194006 | A loose fuel cap, a vapor leak, or a failed leak detector (NVLD). |
| SI B11 07 17 | 10161546 | 118002 | Fuel vapor stays in the engine on short winter trips. |
| SI B12 08 18 | 10136333 | 130104, 130108, 130304, 130308, 130709, 13070A, 13070B, 13070C, 130713 to 130716, 130E20, 130F20 | A software error sets cam timing faults. |
| SI B12 13 18 | 10188938 | 21A02D | A software error makes the engine run rough or hesitate. |
| SI B12 28 16 | 10146784 | 123401, 123411, 123412, 123437 | Noise in the engine sensor harness upsets the wastegate signal. |
| SI B11 04 24 | 11008988 | 123432, 123433, 123511 | The wastegate lever corrodes on all-wheel-drive cars. |
| SI B12 10 17 | 10149230 | 1E0001 | A software error lets the idle climb at altitude. |
| SI B12 04 20 | 10172489 | 100213, 10170C | The throttle freezes in the cold. |
| SI B12 31 16 | 10150963 | 10170F | Leaving the ignition on before starting puts the engine in limp mode. |
| SI B12 21 17 | 10176362 | 151001 | A software error makes a cold start rough on the X1 and X2. |
| SI B11 12 19 | 10171479 | 213A2B | The check for the crankshaft sensor wheel was too strict. |
| SI B12 10 21 | 10228426 | 140110, 140210, 140310, 140410 | Software can misjudge the mixture and cause misfires on the 330e, 530e, and X3 xDrive30e. The codes are in Rev 1 (10212786). |
| SI B12 11 25 | 11025668 | 033812 to 033819, 034AA5, 034AA8 | A software error sets mixture and combustion faults on the newest 5 and 7 Series. |
| SI B12 23 19 | 10163995 | 11A002, 160001, 160020, 180001, 180101 | A lost crankshaft signal can damage the catalytic converter. It also covers N20, N26, and N55 cars. Recall 18V-465 replaces the sensor for free on some 2018 and 2019 cars. |
| SI B12 07 21 | 10252038 | 21B209 | The belt to the 48-volt starter generator slips. On a 2021 car, smoke can also mean the loose battery connection of recall 20V-761. |
| SI B11 18 16 | 10146810 | 1D2401, 1D2402, 1D2404 | Coolant gets into the thermostat wiring on the X1. |
| SI B17 02 20 | 10224198 | 20A201 | Old coolant makes gas in the charge air cooling circuit. Its tank can hold pressure on a cold engine. |
| SI B17 03 20 | 10176366 | 20A201, 20A209 | The coolant line connectors leak in the cold. |
| SI B11 22 16 | 10146628 | 1C2002, 1FB801 | An oil pressure warning that is false only below 60 miles. |
| SI B12 07 18 | 10138375 | 1C0102 | A software error sets an oil pressure fault. |
| SI B12 27 17 | 10136715 | 10501D | A software error sets a processor fault. The update comes before a new computer. |
| SI B51 12 19 | 11005449 | 138206, 138207, 21B042, 21B043 | The air flaps behind the grille are blocked or broken. |
| SI B01 03 25 | 11030060 | 138206, 21B042 | The warranty of the lower flap is 15 years or 150,000 miles. |

[The B46, B48, and B58 note](bmw-b48-b58.md) says which of these also give Otto a finding for a generic code.

Otto names any other BMW code as a BMW code that is not in the app's list, and gives his own best knowledge of it as such, as he does for an unlisted P1 code. For a UDS fault whose status says that the test is failing now, the line says so. The KWP2000 status byte is kept but not explained, because BMW's bit layout for it is not confirmed.

This change alters the call brief only for a scan that holds a BMW read, so no existing gate case changes. A gate case for a BMW with DME codes waits for the next paid gate batch, which Kevin approves.

## What the owner sees

Since 2026-12-20, the car screen on both apps shows a BMW engine codes block under Codes when the last scan asked the DME. `BmwCodesSection` in `androidApp/.../ui/BmwCodes.kt` draws it on Android, and `BmwCodesSection.swift` draws it on the iPhone from `BmwCodesView` in `shared/ios`. Each code shows its meaning from `BmwCodeMeanings` and the SI number of each bulletin that covers the car, joined with commas. When no bulletin covers the car, the row shows the number of every bulletin that names the code. A code that Otto's list does not cover sends the owner to Otto. A UDS code whose test is failing now carries a Failing now chip. `BmwFaults.Read.failingNow` in `shared/obd` holds that rule for the screens and for Otto. A read with no faults says "No BMW engine codes." Each failure in the table above gets one line that says why. The rows open nothing, because the scan reads no freeze frame for a DME code.

## Unverified until a real car

Each item below comes from the sources above or from the KWP2000 and UDS standards, not from a read of a real car. The B48 and B58 tester cars in [the tester cars note](tester-cars.md) give the first real check, over UDS. An N52 E9x built from March 2007 would check the KWP2000 path.

- Whether the ELM327 shows the 0xF1 address byte at the start of each reply while extended addressing is on. The parser drops a leading F1 when the next byte is 58, 59, or 7F. If the adapter shows F1 at the start of every frame of a multi-frame reply, the parser does not handle that yet.
- The flow control bytes in `ATFCSD12300000`: the DME address, then 30 00 00, which asks for every frame with no gap.
- The arguments of `18 02 FF FF`, which are standard KWP2000 but not confirmed on an MSV70 or MSV80.
- The UDS status mask 0C. Mask FF might also list faults that are stored but neither pending nor confirmed.
- Whether `ATCEA`, `ATCRA`, and `ATNL` with no argument restore every clone's defaults.

On a real car, the adapter log (`Otto/Elm`) shows each command, each raw reply, and a line that starts with `read BMW engine faults:`. Compare the codes with a BMW scan tool, such as ISTA or a K+DCAN cable with INPA.

## Not done yet

- Other BMW computers, such as the transmission and the DSC, use the same addressing with another target byte.
- MINI cars, and K-line BMWs through a K+DCAN cable.
