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

`BmwCodeFacts` in `shared/voice` adds a line after the generic codes, for the user's own car and for a guest car. Each code carries its meaning when `BmwCodeMeanings` in `shared/garage/.../playbook/BmwCodeMeanings.kt` has it. That table holds only the codes that these BMW bulletins on NHTSA name, with the meanings in our own words:

| Bulletin | NHTSA id | Codes | Finding |
| --- | --- | --- | --- |
| SI B12 14 12, October 2014 | 10149287 | 2A7A, 2A7C, 2A82, 2A87, 2D54, 2D55, 2D5A, 2D5B, 2D60, 2D61, 2D9F, 2DA1, 300C to 300F, and on F-series cars 130104, 130108, 130304, 130308, 130E11, 130F11, 164020, 164021, 164030, and 164031 | VANOS gear bolts loosen or break on N51, N52, and N55 sixes built from September 2009 to as late as April 2012. |
| SI B11 06 16, May 2016 | 10151300 | 2A37, 2A47, and on the F10 and F25 134E08 | Oil leaks past the Valvetronic sensor gasket into the sensor plug or the DME plug on N51 and N52 sixes. |
| SI B01 05 11, December 2012 | 10150364 | 2A17, 2B3A, 2B3B, 2B3C, and 2B3D | The fuel tank leak check pump (DMTL) wears out on 2007 to 2009 X5 3.0si cars with the N52K. |

Otto names any other BMW code as a BMW code that is not in the app's list, and gives his own best knowledge of it as such, as he does for an unlisted P1 code. For a UDS fault whose status says that the test is failing now, the line says so. The KWP2000 status byte is kept but not explained, because BMW's bit layout for it is not confirmed.

This change alters the call brief only for a scan that holds a BMW read, so no existing gate case changes. A gate case for a BMW with DME codes waits for the next paid gate batch, which Kevin approves.

## What the owner sees

Since 2026-12-20, the car screen on both apps shows a BMW engine codes block under Codes when the last scan asked the DME. `BmwCodesSection` in `androidApp/.../ui/BmwCodes.kt` draws it on Android, and `BmwCodesSection.swift` draws it on the iPhone from `BmwCodesView` in `shared/ios`. Each code shows its meaning from `BmwCodeMeanings` and the bulletin's SI number, or says that Otto's list does not cover it and sends the owner to Otto. A UDS code whose test is failing now carries a Failing now chip. `BmwFaults.Read.failingNow` in `shared/obd` holds that rule for the screens and for Otto. A read with no faults says "No BMW engine codes." Each failure in the table above gets one line that says why. The rows open nothing, because the scan reads no freeze frame for a DME code.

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
