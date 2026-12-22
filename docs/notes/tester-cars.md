# Tester cars and what Otto can read on them

The first testers drive the cars below. This page says whether an ELM327 adapter can read each car, and which of the guided live tests can run on it. Written 2026-12-17, from general knowledge, before any of these cars was connected. Every row is a guess until a real read confirms it. Update the row when one does.

Two facts decide most rows:

- An ELM327 adapter reads only OBD-II, which US cars have from model year 1996, EU petrol cars from 2001, and new Japanese-market models from about 2008. A Japanese import or an older car may have the OBD-II plug shape but an older protocol behind it.
- The catalyst test reads a narrowband front sensor (PIDs 0x14 to 0x1B) or a wideband front sensor (PIDs 0x24 to 0x2B or 0x34 to 0x3B), with a narrowband rear sensor. Many cars from about 2010 on, and some earlier ones, have a wideband front sensor. No tester car has run the wideband path on a real car yet. The fuel trim test works on any OBD-II car that reports fuel trims.

| Car | Reads with ELM327 | Fuel trim test | Catalyst test | What it would take |
| --- | --- | --- | --- | --- |
| BMW E36, US 1996-1999 | Yes | Yes | Likely | |
| BMW E36, before 1996 or non-US | No | No | No | BMW's own 20-pin protocol, through an ADS-style interface |
| BMW E46 | Yes for US cars and EU petrol cars from 2001 | Yes | Likely | |
| BMW B48 and B58 engines | Yes, over CAN | Yes | Not yet, wideband front sensor | Wideband sensor support |
| Mitsubishi Lancer, CK and CM generation (Japanese market) | Unlikely | No | No | Mitsubishi's MUT protocol |
| Mitsubishi Lancer Evolution X | Yes, over CAN | Yes | Not yet if the front sensor is wideband | Wideband sensor support |
| Mitsubishi Outlander, 2003 on | Yes | Yes | Depends on year | Wideband sensor support for newer years |
| Honda Civic Type R FD2 (Japanese market) | Probably, needs a real test | Probably | Not yet if the front sensor is wideband | A real read first |
| Honda EG6, and B16 or B18 cars on an OBD1 ECU | No | No | No | A Honda OBD1 datalogger, such as a socketed ECU or a Hondata-style board |
| Honda EK, US 1996-2000 on its stock ECU | Yes | Yes | Likely | |
| Honda K-series cars | Yes | Yes | Not yet, wideband front sensor | Wideband sensor support |
| Suzuki Swift Sport ZC31S | Yes over the ISO 9141 K line for export cars, unsure for Japanese ones | Yes | Likely | A real read for Japanese cars |
| Suzuki Swift Sport ZC32S and ZC33S | Yes | Yes | Depends on the front sensor | Wideband sensor support if needed |
| Mazda MX-5 NA, 1990-1995 | No | No | No | Mazda's OBD1 protocol |
| Mazda MX-5 NB, NC and ND | Yes | Yes | NB and NC likely, ND not yet | Wideband sensor support for the ND |
| Nissan S13 with an SR20 or KA24 | No | No | No | Nissan Consult, through a Consult cable |
| Jeep Cherokee XJ, 1996-2001 | Yes, over J1850 VPW, which most ELM327 adapters speak | Yes | Likely | |
| Jeep Cherokee XJ, before 1996 | No | No | No | Chrysler's own protocol |
| Ford F-150 with the 3.5 EcoBoost | Yes, over CAN | Yes | Not yet, wideband front sensor | Wideband sensor support |

## Cars an adapter cannot read

Some of these cars can still blink their own codes on the check engine light. Otto has a repair guide that walks the user through it:

- The 1992 to 1995 Honda Civic and del Sol, which covers the EG6.
- The 1990 to 1995 Mazda Miata, in two guides, because the codes changed in 1994.
- The CK and CM Mitsubishi Lancer.
- The Nissan S13.
- The 1992 to 1995 BMW E36.

The guides are steps for the user to follow. The app reads nothing from these cars. A Cherokee from before 1996 also cannot be read, and it gets the repair guides that need no reader.

## What Otto knows about the Mitsubishis, the XJ, and the S13

Each page lists the codes, bulletins, guides, and gaps:

- [Mitsubishi](mitsubishi-coverage.md): the CK and CM Lancer, the Evolution X, and the Outlander. The tester Outlander is a 2020 2.4 with the CVT-8.
- [Jeep Cherokee XJ](jeep-xj-coverage.md).
- [Nissan S13 and 240SX](nissan-s13-coverage.md).

## BMW engine computer codes

A scan of a BMW on D-CAN also reads BMW's own codes from the engine computer. See [BMW fault memory](bmw-fault-memory.md). What Otto knows about each car is in [the E36 and E46 note](bmw-e36-e46.md) and [the B46, B48, and B58 note](bmw-b48-b58.md).

- The B48 and B58 cars should answer over UDS. They are the first real check of that read.
- The E36 and E46 use K-line, so an ELM327 cannot read their BMW codes. Otto gets their generic codes only.

## Follow-ups

- Wideband front sensor support for the catalyst test. It covers most cars from about 2010 on, including the F-150, the B48 and B58, the K-series and the Evo X.
- Make, model and engine variants in the playbooks. The first ones are in, from the makers' bulletins that NHTSA publishes. See [playbook variants](playbook-variants.md) for what each tester car got and the gaps.
- Pre-OBD-II protocols (Honda OBD1, Nissan Consult, Mitsubishi MUT, BMW 20-pin) need their own adapters. They are out of scope until the owner decides otherwise.
