# Mitsubishi coverage

This page records what Otto knows about three Mitsubishis: the CK and CM Lancer (1996 to about 2003, Asian and Japanese market), the Lancer Evolution X, and the Outlander in every US generation. It lists each source, what the source confirmed, what was left out, and the gaps. Written 2026-12-21, and extended for the Evolution X, the CK and CM Lancer, and the US Mirage on 2026-12-22. No car on this page has been connected to Otto yet.

The code lives in `shared/garage`, in the files whose names start with `Mitsubishi`, and in the guide files whose names start with `EvoX`, `Outlander`, and `ClassicLancer`. The maker code titles are in `shared/obd/dtc/checked/mitsubishi.csv`. See [playbook variants](playbook-variants.md), [repair guides](repair-guides.md), and [maker codes](maker-codes.md) for the rules.

## What each car got

| Car | Bulletins | Owner and shop reports | Leak map | Guides |
| --- | --- | --- | --- | --- |
| Lancer Evolution, 2003-2006 | 3 | None | None | None |
| Lancer Evolution X, 2008-2015 | 13 | Chain, fuel pump relay, shift forks, first gear lock-out | 4B11T | Plugs, relay, chain check, SST fluid, all-wheel control fluid, boost check, fuel smell, drive belt, transfer case oil, gearbox oil, rear differential oils, clutch hydraulics, brake pads |
| Lancer Ralliart, 2009-2015 | 10 | The same | 4B11T | Relay, chain check, boost check, fuel smell, transfer case oil |
| Outlander 2003-2006, 2.4 | 2 | None | None | Transmission fluid check |
| Outlander 2007-2013, 2.4 | 5 | None | 4B12 | Plugs and coils, CVT fluid |
| Outlander 2007-2013, 3.0 V6 | 4 | None | 6B31 | Transmission fluid check, throttle body cleaning |
| Outlander 2014-2021 | 8 | Purge valve | None | Purge valve. The 2.4 also gets plugs and coils, PCV valve, and air flow sensor. From 2016 it gets CVT fluid and the CVT water hose leak too. |
| Outlander 2022 on | 6 | None | None | None |
| Lancer 2002-2017, not turbo | 12 | None | 4B12 for the 2.4 | CVT fluid for the 2008-2015 2.0 |
| CK and CM Lancer, 1996-2001 | None | None | None | Flash codes, throttle body cleaning, valve clearance, spark plugs, rough idle, timing belt |
| US Mirage, 1997-2002 | 3 | None | None | Spark plugs, rough idle, timing belt |

A bulletin count is the number of bulletins below that reach at least one year and engine in the row. The bulletins that `BulletinVariants.kt` already held are not counted. The maker code titles and the full playbooks apply to every Mitsubishi.

A Ralliart decodes from its VIN as a plain "Lancer" with a 2.0 and no word about the turbo. Its entries therefore reach a car whose typed name says Ralliart, or a 2.0 Lancer that is known to be turbocharged. A plain "Lancer" 2.0 gets none of them.

## Bulletins

Each bulletin was read as a PDF with `tools/playbooks/read_bulletin.py`. For the ones with a link, NHTSA holds only a one-line summary, and the full text is on the linked page. The first version of this page used the summaries. The [second pass of the fact-check](fact-check-2026-12-21.md#entries-that-landed-the-same-day) read the full text, and six of the seven summaries had misled Otto about the car, the engine, the years, or the part.

| NHTSA id | Number | Codes | Cars |
| --- | --- | --- | --- |
| 10170691 | TSB-12-13-006 | P0012 | Evo X 2008-2011, Ralliart 2009-2011 |
| 10039588 | TSB-12-13-002 | P0016, P0017 | Four-cylinders 2010-2011 |
| 10173900 | TSB-13-13-009 | P1235, P0068 | Evo X 2008-2014 |
| 10174064 | SC-13-004 | P1241, P061A | Evo X and Ralliart 2008-2014 |
| 10054444 | TSB-13-13-008 | P1235, P1241, P061A, P0068 | Outlander, Lancer, Outlander Sport, 2007-2015 |
| 10056331 | TSB-14-13-001 | P061A, P0068 | Outlander Sport 2.0 2014 |
| 10098762 | TSB-15-13-002 | P2097 | Four-cylinders 2011-2014 |
| 10053648 | TSB-13-13-007 | P2096, P2097 | Outlander V6 2014 |
| 10052273 | TSB-13-13-005REV | P2100 | Outlander V6 2010-2012 |
| 10172187 | TSB-13-13-002REV | P0145 | Lancer and Outlander Sport 2.0 2011 |
| 10133197 | TIN-18-13-001 | P0657 | Outlander, Outlander Sport, Mirage, 2013-2018 |
| 10159648 | TSB-19-13-003 | U0100, U0101, P0657 | Most cars 2007-2019 |
| None | [Safety recall SR-17-005, NHTSA 17V-609](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=17V609000) | U0100 | Outlander 2015-2017, Lancer and Outlander Sport 2015-2016, Evo X 2015 |
| 10246268 | TSB-22-16-001REV2 | P0300 to P0304 | Outlander 2.4, Outlander Sport, Eclipse Cross, 2019-2022 |
| 11013874 | TSB-22-13-001REV | P0401, P0404 | Outlander 2022-2024 |
| 10241921 | TSB-23-13-004 | P0400, P0401 | Outlander Sport 2019-2023 |
| 10238884 | SC-23-001 | P0544 to P0546, P2081, P159F | Outlander 2022-2023 |
| 11037166 | SC-26-003 | P0128, P2096, P050A | Outlander 2026 |
| 10173218 | SC-13-002 | P0420 | Evo 2006 |
| 10021291 | [TSB-07-11-001](https://charm.li/Mitsubishi/2006/Lancer%20L4-2.0L%20SOHC/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20Hard%2FNo%20Start%2FDTC%20P0335%20or%20P0340%20Set/) | P0335, P0340 | Lancer 2.0 2002-2007 |
| 10020043 | [TSB-06-13-006REV](https://charm.li/Mitsubishi/2006/Lancer%20L4-2.0L%20SOHC/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20False%20MIL%20ON%2FDTC%27s%20P0335%2FP0340/Overview/) | P0335, P0340 | Lancer 2004-2006, Outlander 2005-2006 |
| 10019920 | [TSB-06-13-007](https://charm.li/Mitsubishi/2006/Outlander%20L4-2.4L%20SOHC/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20MIL%20ON%2FDTC%27s%20P0134%2FP0154%20Set/) | P0134, P0154 | Lancer 2.4 and Outlander 2006 |
| 10019922 | [TSB-06-13-004](https://charm.li/Mitsubishi/2004/Lancer%20Evolution%20L4-2.0L%20DOHC%20Turbo/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20MIL%20ON%2FDTC%27s%20P0300%20or%20P0301-P0304%20Set/) | P0300 to P0304 | Evo 2003-2005 |
| 10005270 | [TSB-03-13-009](https://charm.li/Mitsubishi/2003/Lancer%20L4-2.0L%20SOHC/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20MIL%20ON%2FDTC%20P0507%20Set/) | P0507 | Lancer 2002-2003 |
| 10024799 | [TSB-08-13-006REVIII](https://charm.li/Mitsubishi/2008/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20Idle%20Speed%20Drop%2FMIL%20ON%2FDTC%20P1320/Overview/) | P1320 | Evo X 2008-2009, Ralliart 2009 |
| None | [TSB-10-13-012](https://charm.li/Mitsubishi/2008/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Controls%20-%20MIL%20ON%2FDTC%20P0133%20Set/Overview/) | P0133 | Evo X 2008-2009, Ralliart 2009 |
| None | [TSB-10-13-007](https://charm.li/Mitsubishi/1998/Mirage%20Coupe%20DE%20L4-1468cc%201.5L%20SOHC%20MFI/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20Revised%20Misfire%20DTC%20Information/) | P0300 to P0304 | The bulletin covers every Mitsubishi from 1995. Otto shows it for the Evo X 2008-2010, the Ralliart 2009-2010, and the Mirage 1997-2002. |
| None | [TSB-99-13-007](https://charm.li/Mitsubishi/1998/Mirage%20Coupe%20DE%20L4-1468cc%201.5L%20SOHC%20MFI/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/PCM%20-%20DTC%20P0120%20TP%2FEngine%20Surge%2FSag/) | P0120 | Mirage 1998-1999 |
| None | [TT-124-15-001](https://charm.li/Mitsubishi/1998/Mirage%20Coupe%20DE%20L4-1468cc%201.5L%20SOHC%20MFI/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Powertrain%20-%20DTC%20P0172%20%26%20P0175/) | P0172 | The bulletin covers all models in March 2006. Otto shows it for the Evo 2003-2006, the Lancer 2002-2006, and the Mirage 1997-2002. |
| 10091782 | TSB-16-22-003 | The SST mechatronic list | Evo X and Ralliart |
| 10172209 | TSB-13-22-002 | P0841, P0846 | Evo X and Ralliart 2008-2013 |
| 10057510 | TSB-14-22-005 | C161E | Evo X and Ralliart |
| None | [TSB-11-22-002](https://charm.li/Mitsubishi/2010/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Drivetrain%20Controls%20-%20MIL%20ON%2FDTC%20C161E%20Set/) | C161E | Evo X 2008-2011, Ralliart 2009-2011 |
| 10252691 | TSB-20-23-001REV4 | P0776, P0730, P0741, P084A, P0969, P2719 | CVT-8 cars 2015-2024. The 2.4 Outlander Sport is covered only from 2018. |
| 10182328 | TSB-20-23C-001 | P1740 | Outlander Sport 2015-2017 |
| 10234022 | TSB-23-23-002 | P0780, P0706 | Outlander 2022-2023 |
| 10204203 | TIN-21-23-001 | P0780 | Outlander 2022 |
| 10022412 | [TSB-07-23-006](https://charm.li/Mitsubishi/2007/Outlander%202WD%20V6-3.0L%20%286B31%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/A%2FT%20Controls%20-%20Service%20Required%20Message%2FFailsafe%20Mode/Overview/) | P0712, P0713 | Outlander 2007 |
| 10142737 | TSB-18-23-001 | U0431 | Outlander 2014-2018 |
| 10098938 | TSB-17-23-001 | P0317 | Outlander V6 2017 |

The titles of TSB-13-13-008 and TSB-10-13-011 say P1241, but a note inside says P1240. The table uses the title.

## Owner and shop reports

| Car | Codes | What the page confirmed | Source |
| --- | --- | --- | --- |
| Evo X, Ralliart | P0012, P0016, P0017 | The 4B11T chain stretches, the code alone does not prove it, and the indicator check settles it. | [Road Race Engineering](https://roadraceengineering.com/blog/2012/10/15/4b11-timing-chain-good-bad-and-ugly-mostly-ugly-not-so-much-good), [second article](https://roadraceengineering.com/blog/?p=4706) |
| Evo X, Ralliart | P0171 | The black fuel pump relay fails and the engine runs lean. The pages describe a lean mixture under boost and never name P0171. The link is inferred, and Otto says so. | [Road Race Engineering](https://roadraceengineering.com/blog/2012/10/11/black-relays-evo-xralliart/), [AMS](https://www.amsperformance.com/blog/2009/08/26/attention-evo-x-owners-potential-relay-issue-which-may-cause-your-car-to-run-lean/), [Cobb](https://cobbtuning.atlassian.net/wiki/spaces/PRS/pages/541917315/Evo+X+Fuel+Pump+Relay+Replacement) |
| Evo X, Ralliart | Shift fork codes from P1822 to P184B | Fork faults are often inside the gearbox, not in the mechatronic, and the lost gears tell which. | [Sinspeed](https://www.sinspeed.co.uk/?p=5920) |
| Evo X, Ralliart | P1876 | A first gear lock-out has two causes, one in the gearbox and one in the mechatronic. | [Sinspeed](https://www.sinspeed.co.uk/?p=5920) |
| Outlander 2014-2021 | P0458 | The purge valve or its wiring fails, and two T25 screws hold the valve. | [YouCanic](https://www.youcanic.com/diagnosing-a-mitsubishi-outlander/) |

The shift fork codes that report a sensor voltage out of range are not in the Sinspeed entry, because the factory manual blames the transmission computer for them.

## Maker codes and full playbooks

| Titles | Source |
| --- | --- |
| C10xx to C16xx, C2100 to C2205, U1003, U1415 to U1428 | [2008 Evo X manual, group 22A](https://roadraceengineering.com/evo/tech/manual/Manual%20-%20EVO%20X/EVO%20X%20Repair%20Manual/GR00003600-22A.pdf) |
| P1637, P1676, P1802 to P1881, P198D to P198F | [2008 Evo X manual, group 22C](https://roadraceengineering.com/evo/tech/manual/Manual%20-%20EVO%20X/EVO%20X%20Repair%20Manual/GR00003800-22C.pdf) |
| P1231 to P1247, P1506, P1507, P1590, P1603 | [2010 Evo X manual, group 13A](https://roadraceengineering.com/evo/tech/manual/Manual%202010%20EVO%20X/10_GS41EVO_MMNA_SM/GR00004200C-13A.pdf) |
| P1603 on the 2006 and 2007 Raider | [2006 Raider manual](https://charm.li/Mitsubishi/2006/Raider%20V6-3.7L%20SOHC/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1603/) |
| P1021, P1025, P1320 | [Road Race Engineering code list](https://roadraceengineering.com/evox/tech/evox-mil-dtccodes.htm) |
| P1247 on cars without the SST | 2012 Outlander manual, [CVT](https://charm.li/Mitsubishi/2012/Outlander%20AWD%20L4-2.4L%20%284B12%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1247/) and [automatic](https://charm.li/Mitsubishi/2012/Outlander%202WD%20V6-3.0L%20%286B31%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1247/) |
| P1740 | [2012 Outlander manual](https://charm.li/Mitsubishi/2012/Outlander%20AWD%20L4-2.4L%20%284B12%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1740/) |
| P0234 | [2010 Evo X](https://charm.li/Mitsubishi/2010/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P0234/), [2010 Ralliart](https://charm.li/Mitsubishi/2010/Lancer%20Ralliart%20L4-2.0L%20Turbo%20%284B11T%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P0234/), [2006 Evo](https://charm.li/Mitsubishi/2006/Lancer%20Evolution%20L4-2.0L%20DOHC%20Turbo/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P0234/): too much air under boost, a fuel cut, and the causes. |
| P2263 | [2010 Evo X](https://charm.li/Mitsubishi/2010/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P2263/), [2010 Ralliart](https://charm.li/Mitsubishi/2010/Lancer%20Ralliart%20L4-2.0L%20Turbo%20%284B11T%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P2263/): too little air from 3,000 to 5,000 rpm with the throttle open, and the causes. |
| P0243, P0247 | [2010 Evo X](https://charm.li/Mitsubishi/2010/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P0243/), [2010 Ralliart](https://charm.li/Mitsubishi/2010/Lancer%20Ralliart%20L4-2.0L%20Turbo%20%284B11T%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P0243/), [2006 Evo](https://charm.li/Mitsubishi/2006/Lancer%20Evolution%20L4-2.0L%20DOHC%20Turbo/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P0243/). The 29 to 35 ohms come from the [2012 Evo X solenoid page](https://charm.li/Mitsubishi/2012/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Powertrain%20Management/Fuel%20Delivery%20and%20Air%20Induction/Turbocharger/Wastegate%20Solenoid/Testing%20and%20Inspection/). |
| P159F | [NHTSA 10238884](https://static.nhtsa.gov/odi/tsbs/2023/MC-10238884-0001.pdf) |

These titles come mostly from Evo X manuals, and the app shows them for every Mitsubishi. The second pass of the fact-check found 54 of them in the 2007 to 2012 Outlander manuals or the 2008 Lancer manual. They mean the same there, except P1247 and P1740, which now have titles that fit both. For the rest, the same meaning on an Outlander or a Lancer is inferred. On a 1990s Mitsubishi, a P1xxx code can mean something else.

The full playbooks take their causes and checks from the same manuals. Their cost ranges are estimates by the author, not from a source. The four boost codes reach every Mitsubishi. That they mean the same on a turbo Eclipse Cross or Outlander is inferred. The advice to undo a boost controller or a tune is general practice.

## Leak maps

| Engine | Cars | Source |
| --- | --- | --- |
| 4B11T | Evo X 2008-2015, Ralliart 2009-2015 | [2010 Evo X manual, group 15](https://roadraceengineering.com/evo/tech/manual/Manual%202010%20EVO%20X/10_GS41EVO_MMNA_SM/GR00003200-15.pdf) |
| 2.4 4B12 | Outlander 2008-2013, Lancer and Sportback 2009-2015 | [2008 Outlander intake manifold pages](https://workshop-manuals.com/mitsubishi/outlander_2wd/l4-2.4l_(4b12)/engine_cooling_and_exhaust/engine/intake_manifold/component_information/service_and_repair/removal_and_installation/) |
| 3.0 V6 6B31 | Outlander 2007-2013 | [2007 Outlander intake plenum pages](https://workshop-manuals.com/mitsubishi/outlander_2wd/v6-3.0l_(6b31)/powertrain_management/fuel_delivery_and_air_induction/intake_air_plenum/component_information/service_and_repair/page_3343/) |

The gasket spots use a water mist, not carb cleaner, because carb cleaner catches fire easily on a hot engine. The mist check is general practice, not a step from the manual.

A manual page covers one model year. That the other years in the row are laid out the same is inferred.

## Guides

| Guide | Cars | Source and what it confirmed |
| --- | --- | --- |
| `evo-x-spark-plugs` | Evo X 2008-2015 | [2010 manual, group 16](https://roadraceengineering.com/evo/tech/manual/Manual%202010%20EVO%20X/10_GS41EVO_MMNA_SM/GR00003300-16.pdf): the gap, both torques, and the rule not to adjust the gap. |
| `evo-x-fuel-pump-relay` | Evo X, Ralliart | [Road Race Engineering](https://roadraceengineering.com/blog/2012/10/11/black-relays-evo-xralliart/): the location, the colors, and the part number. |
| `evo-x-timing-chain-check` | Evo X, Ralliart | [Road Race Engineering](https://roadraceengineering.com/blog/2012/10/15/4b11-timing-chain-good-bad-and-ugly-mostly-ugly-not-so-much-good), which prints the factory check: the indicator, the sealant, and the torques. |
| `evo-x-sst-fluid` | Evo X 2008-2015 | [TSB-11-22-003](https://charm.li/Mitsubishi/2008/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/TC-SST%20Transmission%20-%20Corrected%20Drain%20Plug%20Locations/) and the [2010 manual](https://charm.li/Mitsubishi/2010/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Automatically%20Shifted%20Manual%20Transmission%2FTransaxle/Service%20and%20Repair/Procedures/Transmission%20Fluid%20Replacement/): the order of the plugs, the amount, and the torque. They replace the 2008 manual page that the guide used first. [TSB-09-22-006](https://charm.li/Mitsubishi/2008/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/MT%20-%20Fluid%20Filter%20Removal%2FInstallation/) covers the filter, which became a separate part in May 2009. |
| `evo-x-awc-fluid-check` | Evo X 2008-2015 | [2008 manual, group 27](https://roadraceengineering.com/evo/tech/manual/Manual%20-%20EVO%20X/EVO%20X%20Repair%20Manual/GR00001900-27.pdf): the 90 minute rest, the marks, and the fluid. Bleeding needs the factory scan tool. |
| `evo-x-boost-check` | Evo X, Ralliart | [2012 manual, boost pressure](https://charm.li/Mitsubishi/2012/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Powertrain%20Management/Fuel%20Delivery%20and%20Air%20Induction/Turbocharger/Testing%20and%20Inspection/Intake%20Charge%20Pressure%20Check/), [bypass valve](https://charm.li/Mitsubishi/2012/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Powertrain%20Management/Fuel%20Delivery%20and%20Air%20Induction/Turbocharger/Air%20Bypass%20Valve/Testing%20and%20Inspection/), [actuator](https://charm.li/Mitsubishi/2012/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Powertrain%20Management/Fuel%20Delivery%20and%20Air%20Induction/Turbocharger/Wastegate%20Actuator/Testing%20and%20Inspection/), and [solenoids](https://charm.li/Mitsubishi/2012/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Powertrain%20Management/Fuel%20Delivery%20and%20Air%20Induction/Turbocharger/Wastegate%20Solenoid/Testing%20and%20Inspection/): every number. The Ralliart range is from its [2010 manual](https://charm.li/Mitsubishi/2010/Lancer%20Ralliart%20L4-2.0L%20Turbo%20%284B11T%29/Repair%20and%20Diagnosis/Powertrain%20Management/Fuel%20Delivery%20and%20Air%20Induction/Turbocharger/Testing%20and%20Inspection/Intake%20Charge%20Pressure%20Check/). |
| `evo-x-fuel-smell-check` | Evo X and Ralliart, 2008-2009 and 2014-2015 | [Recall 09V-349](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=09V349000) for the fuel return pipe and [recall 15V-546](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=15V546000) for the tank. |
| `evo-x-drive-belt` | Evo X 2008-2015 | [2012 manual](https://charm.li/Mitsubishi/2012/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Drive%20Belts%2C%20Mounts%2C%20Brackets%20and%20Accessories/Drive%20Belt/Service%20and%20Repair/): the tensioner, the lock pin, and the check. [Recall 14V-562](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=14V562000): the belt that comes off 2008-2011 cars. |
| `evo-x-transfer-case-oil` | Evo X, Ralliart | [2010 manual](https://charm.li/Mitsubishi/2010/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Transfer%20Case/Service%20and%20Repair/Procedures/Transfer%20Oil%20Replacement/) and the [Ralliart manual](https://charm.li/Mitsubishi/2010/Lancer%20Ralliart%20L4-2.0L%20Turbo%20%284B11T%29/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Transfer%20Case/Service%20and%20Repair/Procedures/Transfer%20Oil%20Replacement/): the oil, the amount, and the torques. |
| `evo-x-manual-gearbox-oil` | Evo X with the five-speed | [2010 manual](https://charm.li/Mitsubishi/2010/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Manual%20Transmission%2FTransaxle/Service%20and%20Repair/Procedures/Transmission%20Oil%20Replacement/): the oil, the amount, and the torques. |
| `evo-x-rear-differential-oil` | Evo X | 2012 manual, [both chambers](https://charm.li/Mitsubishi/2012/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Differential%20Assembly/Service%20and%20Repair/Procedures/Rear%20Axle/Gear%20Oil%20Change/): the two oils, the amounts, and the slow fill. The [torque transfer page](https://charm.li/Mitsubishi/2012/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Differential%20Assembly/Service%20and%20Repair/Procedures/Rear%20Axle%20Oil%20%28For%20Torque%20Transfer%20Mechanism%20Part%29%20%28Change%29/) gives the torques. |
| `evo-x-clutch-pedal-check` | Evo X with a clutch pedal | [Recall 13V-446](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=13V446000) for the master cylinder, and the [2010 manual](https://charm.li/Mitsubishi/2010/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Clutch/Clutch%20Hydraulic%20System/Service%20and%20Repair/) for the bleeding, the fluid, and the torque. |
| `evo-x-brake-pads` | Evo X | 2012 manual, [replacement](https://charm.li/Mitsubishi/2012/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Brakes%20and%20Traction%20Control/Disc%20Brake%20System/Brake%20Pad/Service%20and%20Repair/Brake%20Pad%20Replacement/) and [limits](https://charm.li/Mitsubishi/2012/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Brakes%20and%20Traction%20Control/Disc%20Brake%20System/Brake%20Pad/Testing%20and%20Inspection/). The wheel nut torque is from the [2015 owner manual](https://www.mitsubishi-motors.ca/content/dam/mitsubishi-motors-ca/en/manuals/lancer-evo/15_LANCER_EVO_English.pdf), page 8-10. |
| `outlander-24-spark-plugs` | Outlander 2.4 2008-2013 | [1A Auto](https://www.1aauto.com/how-to-replace-spark-plug-2007-2013-mitsubishi-outlander/video/58165): the sockets and the order. Its torque of 13 foot-pounds is the V6 value. |
| `outlander-cvt-fluid` | Outlander 2.4 2008-2013 | [2008 manual page](https://workshop-manuals.com/mitsubishi/outlander_2wd/l4-2.4l_(4b12)/maintenance/fluids/fluid_cvt/component_information/service_and_repair/procedures/): the temperature, the fluid, the amount, and the torque. |
| `lancer-cvt-fluid` | Lancer 2.0 2008-2015 | [2011 manual page](https://manuals.autorepairshq.com/Mitsubishi/2011/Lancer%20L4-2.0L%20%284B11%29/Repair%20and%20Diagnosis/Maintenance/Fluids/Fluid%20-%20CVT/Service%20and%20Repair/Procedures): the same facts for the 2.0. The page was read as a stored copy. |
| `outlander-v6-transmission-fluid-check` | Outlander V6 2007-2013 | [2007 manual page](https://workshop-manuals.com/mitsubishi/outlander_2wd/v6-3.0l_(6b31)/maintenance/fluids/fluid_a/t/component_information/service_and_repair/procedures/): the temperature, the H mark, and the fluid. |
| `outlander-2003-transmission-fluid-check` | Outlander 2003-2006 | [2003 manual page](https://workshop-manuals.com/mitsubishi/outlander_awd/l4-2.4l_sohc/maintenance/fluids/fluid_a/t/component_information/service_and_repair/a/t_fluid_check/): the temperature, the HOT mark, and the fluid. |
| `outlander-v6-throttle-body-cleaning` | Outlander V6 2007-2013 | [2007 manual page](https://workshop-manuals.com/mitsubishi/outlander_2wd/v6-3.0l_(6b31)/powertrain_management/fuel_delivery_and_air_induction/throttle_body/component_information/service_and_repair/procedures/): the cloth method, the dark coating, and the reset. |
| `outlander-purge-valve` | Outlander 2014-2021 | [YouCanic](https://www.youcanic.com/diagnosing-a-mitsubishi-outlander/): the hoses, the plug, and the T25 screws. |
| `outlander-2014-spark-plugs` | Outlander 2.4 2014-2020 | [Paul's Travel Pictures](https://www.paulstravelpictures.com/2014-2021-Mitsubishi-Outlander-Spark-Plugs-Replacement-Guide/index.html), done on a 2020 Outlander SEL 2.4: the bolts, the plug and coil part numbers, and the torque. The advice to replace all four coils is from bulletin 10246268. |
| `outlander-cvt-8-fluid` | Outlander 2.4 2016-2020 | [2017 manual page](https://mmc-manuals.ru/manuals/outlander_iii/online/Service_Manual_2013/2017/23/html/M123121180098700ENG.HTM): the fluid, the amount, the torque, the temperature, and the reset. |
| `outlander-cvt-water-hose` | Outlander 2.4 2016-2020 | [Bulletin 10179518, TSB-20-14-002](https://static.nhtsa.gov/odi/tsbs/2020/MC-10179518-0001.pdf): the cause, the revised clamp, and the marks. |
| `outlander-pcv-valve` | Outlander 2.4 2014-2020 | [Paul's Travel Pictures](https://www.paulstravelpictures.com/2014-2021-Mitsubishi-Outlander-PCV-Valve-Replacement-Guide/index.html): the place, the rattle test, the part number, and the low torque. |
| `outlander-maf-sensor` | Outlander 2.4 2014-2020 | [Paul's Travel Pictures](https://www.paulstravelpictures.com/2014-2021-Mitsubishi-Outlander-Mass-Air-Flow-Sensor-Replacement-Guide/index.html): the place, the T20 screws, the part number, and the cleaning rules. |
| `ck-lancer-flash-codes` | CK and CM Lancer | [1996 manual, group 00](https://tech.mirage-performance.com/Manuals/Lancer/Lancer_1996-99_AU_FSM/lancer/00/9600p232.pdf) for the method. The code list comes from [group 13A](https://tech.mirage-performance.com/Manuals/Lancer/Lancer_1996-99_AU_FSM/lancer/13/9613ap31.pdf). The [1999 supplement](https://tech.mirage-performance.com/Manuals/Lancer/Lancer_1996-99_AU_FSM/lancer/13/9913ap24.pdf) shows pins 4 and 5 as ground, and adds code 54, the immobilizer. |
| `ck-lancer-throttle-body-cleaning` | CK and CM Lancer | [1996 manual, group 13A](https://tech.mirage-performance.com/Manuals/Lancer/Lancer_1996-99_AU_FSM/lancer/13/9613ap31.pdf): every step. |
| `ck-lancer-valve-clearance` | CK and CM Lancer | 1996 manual, [4G1 engines](https://tech.mirage-performance.com/Manuals/Lancer/Lancer_1996-99_AU_FSM/lancer/11/964g1p34.pdf) and [4G9 engines](https://tech.mirage-performance.com/Manuals/Lancer/Lancer_1996-99_AU_FSM/lancer/11/964g9p22.pdf): the order, the gaps, and the torques. The 1997 pages for the [4G15](https://tech.mirage-performance.com/Manuals/Lancer/Lancer_1996-99_AU_FSM/lancer/11/974g1p1.pdf) and the [4G93](https://tech.mirage-performance.com/Manuals/Lancer/Lancer_1996-99_AU_FSM/lancer/11/974g9p23.pdf) say that they have no lash adjusters either. |
| `ck-lancer-spark-plugs` | CK and CM Lancer, US Mirage 1997-2002 | [1996 manual, group 16](https://tech.mirage-performance.com/Manuals/Lancer/Lancer_1996-99_AU_FSM/lancer/16/9616p349.pdf): the plug types, the gaps, the wires, and the firing order. The 1998 Mirage manual gives its [1.5 plugs](https://charm.li/Mitsubishi/1998/Mirage%20Coupe%20DE%20L4-1468cc%201.5L%20SOHC%20MFI/Repair%20and%20Diagnosis/Maintenance/Tune-up%20and%20Engine%20Performance%20Checks/Spark%20Plug/Specifications/) and [1.8 plugs](https://charm.li/Mitsubishi/1998/Mirage%20Coupe%20LS%20L4-1834cc%201.8L%20SOHC%20MFI/Repair%20and%20Diagnosis/Maintenance/Tune-up%20and%20Engine%20Performance%20Checks/Spark%20Plug/Specifications/). The [2000 manual](https://charm.li/Mitsubishi/2000/Mirage%20Coupe%20DE%20L4-1468cc%201.5L%20SOHC%20MFI/Repair%20and%20Diagnosis/Maintenance/Tune-up%20and%20Engine%20Performance%20Checks/Spark%20Plug/Application%20and%20ID/) changes the 1.5 plug to a BPR5EKU, and the [2002 manual](https://charm.li/Mitsubishi/2002/Mirage%20Coupe%20DE%20L4-1468cc%201.5L%20SOHC%20MFI/Repair%20and%20Diagnosis/Maintenance/Tune-up%20and%20Engine%20Performance%20Checks/Spark%20Plug/Specifications/) gives that plug a gap of 0.6 to 0.8 millimeters. |
| `ck-lancer-rough-idle-check` | The same | [1998 Mirage compression check](https://charm.li/Mitsubishi/1998/Mirage%20Coupe%20DE%20L4-1468cc%201.5L%20SOHC%20MFI/Repair%20and%20Diagnosis/Maintenance/Tune-up%20and%20Engine%20Performance%20Checks/Compression%20Check/Testing%20and%20Inspection/) for the steps. The Lancer engine pages above give the 1.3 and 1.6 values. The idle motor test is from [group 13A](https://tech.mirage-performance.com/Manuals/Lancer/Lancer_1996-99_AU_FSM/lancer/13/9613ap31.pdf), which wants the coolant at 68 degrees Fahrenheit or colder. The 1998 Mirage manual has the same test and the same limit. The worn valve guides are from [TSB-98-11-001](https://charm.li/Mitsubishi/1998/Mirage%20Coupe%20DE%20L4-1468cc%201.5L%20SOHC%20MFI/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20-%20Exhaust%20Valve%20Leak%2FRough%20Idle/). |
| `ck-lancer-timing-belt` | The same | The Lancer engine pages above, and the 1998 Mirage pages for the [1.5](https://charm.li/Mitsubishi/1998/Mirage%20Coupe%20DE%20L4-1468cc%201.5L%20SOHC%20MFI/Repair%20and%20Diagnosis/Maintenance/Timing%20Belt/Service%20and%20Repair/), the [1.8](https://charm.li/Mitsubishi/1998/Mirage%20Coupe%20LS%20L4-1834cc%201.8L%20SOHC%20MFI/Repair%20and%20Diagnosis/Maintenance/Timing%20Belt/Service%20and%20Repair/), and the [interval](https://charm.li/Mitsubishi/1998/Mirage%20Coupe%20DE%20L4-1468cc%201.5L%20SOHC%20MFI/Repair%20and%20Diagnosis/Maintenance/Timing%20Belt/Specifications/). [Recall 00V-311](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=00V311001) and [recall 01V-340](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=01V340001) cover the pulley bolt. The [2000 Mirage 1.8 overhaul page](https://charm.li/Mitsubishi/2000/Mirage%20Coupe%20LS%20L4-1834cc%201.8L%20SOHC%20MFI/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Service%20and%20Repair/Overhaul/Timing%20Belt/) and the [4G9 engine manual](https://tech.mirage-performance.com/Manuals/Lancer/Lancer_1996-99_AU_FSM/lancer/11/4g9186.pdf) warn that a turning cam can hit the pistons, and give the three-tooth step that prevents it. The twin-cam procedure in the [4G1](https://tech.mirage-performance.com/Manuals/Lancer/Lancer_1996-99_AU_FSM/lancer/11/4g1196.pdf) and 4G9 engine manuals is different, so the guide stops for those engines. |

- The two automatic transmission checks tell the user to leave the engine running. The manual pages do not say so in words. The step is from general knowledge.
- The CVT-8 fluid guide tells the user to measure what drains and pour the same amount back, because the sources disagree on the amount. The 2017 Outlander page says about 3.5 L. Two other Mitsubishi pages that do not name their model say [4.8 L](https://mitsubishitechinfo.com/data/NS/2019/23/HTML/M123121180121400USA.htm) and [3.5 L](https://mitsubishitechinfo.com/data/ZC/2021/23/HTML/M12312118A001100USA.htm), and an owner measured about 5.5 L. All agree on CVTF-J4.
- An owner thread says that the 2014 and 2015 Outlander 2.4 have an older CVT than the CVT-8, so the fluid guide starts at 2016, like bulletin 10252691.
- The water hose bulletin names every 2016-2020 Outlander. The guide is limited to the 2.4, because the V6 has no CVT.
- No page says which plug is which on the Evo X rear differential in words. The figure shows it, so the guide sends the user to the drawing and stops an unsure user.
- The manual only says to pump the pedal with the nipple open. The guide closes the nipple before the pedal comes up, which is general practice. So are the engine support in the timing belt guide and the pedal pumping after a pad change.
- Each Evo X page covers one model year. That the other years use the same steps is inferred. The 2015 owner manual gives the same oils.
- The valve damage warning was read for the 1.6 and 1.8. That the 1.3 and 1.5 need the same care, and that the three-tooth step is safe on them, is inferred. The manuals show no balance shaft belt on any of the four single-cam engines.
- Times and difficulty ratings are the author's estimates.
- The CK manual is for Australian cars. That a Japanese-market car flashes the same codes is inferred.
- The flash code guide matches the name "Lancer" only through 2001, because a US 2002 Lancer speaks OBD-II. A 2002 or 2003 CK owner gets it by typing "Lancer CK" or "Lancer CM". The US Mirage of 1997-2002 is left out for the same reason. It is also left out of the valve clearance guide, because its manual lists hydraulic adjusters.

## Facts from other pages

The [second pass of the fact-check](fact-check-2026-12-21.md#entries-that-landed-the-same-day) added these facts, or corrected what the first source said.

| Entry | Fact | Page |
| --- | --- | --- |
| Every fluid guide | Nobody runs the engine or moves the lever while the car is raised. Most stand makers forbid stands at both ends of a car. | [Mitsubishi owner manual, page 8-9](https://www.mitsubishi-motors.ca/content/dam/mitsubishi-motors-ca/en/manuals/outlander/18_Outlander_English.pdf), [Harbor Freight stands](https://manuals.harborfreight.com/manuals/58000-58999/58623-193175442482.pdf) |
| `outlander-cvt-fluid`, `lancer-cvt-fluid` | CVTF-J1 up to 2011 and CVTF-J4 from 2012. A 2008 or 2009 drains 6.3 quarts. Later cars drain 5.8 on the Outlander and 5.4 on the Lancer. | [2012 Outlander](https://charm.li/Mitsubishi/2012/Outlander%20AWD%20L4-2.4L%20%284B12%29/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Continuously%20Variable%20Transmission%2FTransaxle/Service%20and%20Repair/Procedures/Transmission%20Fluid%20Change/), [2012 Lancer](https://charm.li/Mitsubishi/2012/Lancer%20FWD%20L4-2.0L%20%284B11%29/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Continuously%20Variable%20Transmission%2FTransaxle/Service%20and%20Repair/Procedures/Transmission%20Fluid%20Change/), [2009 Outlander](https://charm.li/Mitsubishi/2009/Outlander%202WD%20L4-2.4L%20%284B12%29/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Continuously%20Variable%20Transmission%2FTransaxle/Service%20and%20Repair/Removal%20and%20Replacement/Transmission%20Fluid%20Replacement/) |
| `outlander-v6-transmission-fluid-check` | ATF-J2 for 2007 to 2009 and ATF-J3 for 2010 to 2013. | [NHTSA 10171519](https://static.nhtsa.gov/odi/tsbs/2013/MC-10171519-0001.pdf), [2010 manual](https://charm.li/Mitsubishi/2010/Outlander%20AWD%20V6-3.0L%20%286B31%29/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Automatic%20Transmission%2FTransaxle/Service%20and%20Repair/Procedures/Transmission%20Fluid%20Level%20Check/), [2009 manual](https://charm.li/Mitsubishi/2009/Outlander%202WD%20V6-3.0L%20%286B31%29/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Automatic%20Transmission%2FTransaxle/Service%20and%20Repair/Procedures/Fluid%20Inspection/) |
| `outlander-24-spark-plugs` | 25 newton meters, which is 19 foot-pounds. | [2012 manual](https://charm.li/Mitsubishi/2012/Outlander%20AWD%20L4-2.4L%20%284B12%29/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Spark%20Plug/Service%20and%20Repair/Removal%20and%20Replacement/) |
| `outlander-v6-throttle-body-cleaning` | After the reset, the engine learns its idle in 10 minutes in park with the accessories off. | [2012 manual](https://charm.li/Mitsubishi/2012/Outlander%202WD%20V6-3.0L%20%286B31%29/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Service%20and%20Repair/Procedures/Learning%20Procedure%20For%20Idling%20In%20MFI%20Engine/) |
| `evo-x-timing-chain-check` | Many cars built from October 2009 have no upper chain guide. | [TSB-13-11-004](https://charm.li/Mitsubishi/2010/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20-%20Upper%20Timing%20Chain%20Guide%20Eliminated/) |
| `evo-x-timing-chain-check` | On a 2010 car, the learned value is cleared before the look at the chain. | [TSB-10-11-002](https://charm.li/Mitsubishi/2010/Lancer%20Evolution%20L4-2.0L%20Turbo%20%284B11T%2FC%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20-%20Revised%20Timing%20Chain%20Stretch%20Visual%20Inspection/) |
| `ck-lancer-throttle-body-cleaning` | The ignition is off before the battery cable comes off. | [1996 manual, group 00](https://tech.mirage-performance.com/Manuals/Lancer/Lancer_1996-99_AU_FSM/lancer/00/9600p232.pdf) |
| C1000 | Recalls fix the brake light switch for free on some 2007 to 2009 Outlanders and 2013 Outlander Sports. | [14V-564](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=14V564000), [08V-680](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=08V680000), [13V-116](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=13V116000) |
| P0420, 2006 Evo | The converter stays covered up to 100,000 miles, however old the car is. | [SC-13-002](https://static.nhtsa.gov/odi/tsbs/2013/MC-10173218-0001.pdf) |
| P0335 and P0340, Lancer 2.0 | The camshaft can wear along with the sensor's support. | [Mitsubishi Tech Talk, November 2004](https://charm.li/Mitsubishi/2003/Lancer%20L4-2.0L%20SOHC/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20DTC%20P0335%2FP0340/) |

## Bulletins left out

| Reason | Bulletins |
| --- | --- |
| The bulletin describes a noise or a feel, or names no code. | 10103146, 10183862, and 10194166 (2014-2016 Outlander V6 hard restart), 10028738 (2008 Lancer cold hesitation), 10037325, 10039585, and 10024887 (Evo idle and hesitation), 10098878 (CVT bearing noise), 10056298, 10191961, 11018002, TSB-07-13-007, TSB-05-23-004REVII (2-3 shift flare), TSB-04-13-005 |
| It is a leak with no code. | 10176672, 10144156. Bulletin 10179518, sent again as 10179678, is a guide instead. |
| NHTSA has no PDF, and the summary gives no cause or fix. | 10003121 and 10015711 (P0181), 10003122 (P0421), 10015626 (Evo misfire), 10019927 (P0171), 10015710, 10014353, 10011773, 10015210, 10018361, 10015211, 10018362, 10019921 |
| It only corrects the service manual. | 10035144, 10175781, 10017672, 10098877, 10098881, 10235611, 10228925, 10117841, 10248382, 11003535, 10039589, 10172184, 10173215, 10231410, 10163697, 10166281 |

## Dropped candidates

- **P0299 on the Evo X.** The 2006, 2008, 2010, and 2012 Evo manuals and the 2010 Ralliart manual do not list this code. They use P2263 for low boost. An earlier version of this page said that the manual covers P0299, which was wrong. No Mitsubishi bulletin and no acceptable shop page was found for it.
- **Fluid leak spots for the CK and CM Lancer.** No page was found that says what leaks on them.
- **One crankshaft bolt torque for the 4G engines.** It differs by engine, pulley, and bolt size, so the guide sends the user to the current factory value. The 76 foot-pounds in the 1998 Mirage 1.5 manual was raised by [TSB-98-11-002](https://charm.li/Mitsubishi/1998/Mirage%20Coupe%20DE%20L4-1468cc%201.5L%20SOHC%20MFI/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Cylinder%20Block%20Assembly/Harmonic%20Balancer%20-%20Crankshaft%20Pulley/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20-%20Crankshaft%20Pulley%20Bolt%20Tightening%20Torque/) and again by [TSB-02-11-005](https://charm.li/Mitsubishi/1998/Mirage%20Coupe%20DE%20L4-1468cc%201.5L%20SOHC%20MFI/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Cylinder%20Block%20Assembly/Harmonic%20Balancer%20-%20Crankshaft%20Pulley/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20-%20Crankshaft%20Bolt%20Tightening%20Revision/), so the guide warns against it and gives the later values.
- **Evo X idle and hesitation bulletins TSB-11-13-005 and TSB-08-13-011.** They name no code, and the only fix is dealer software.
- **Outlander 2.4 in the timing chain case leak row.** TSB-08-11-007 names it, but the Outlander was outside this pass.
- **Outlander V6 oil in the spark plug wells, V6 plugs, and the V6 timing belt interval.** No acceptable page was found.
- **Outlander 2003-2006 timing belt and cam sensor reports.** The pages that describe the fix are behind a paywall. The bulletins cover the sensor codes.
- **CVT overheating.** The one page found had only a headline. The CVT fluid guides cover the check that an owner can do.
- **A cam sensor guide for the 4G engines, and a drive belt guide for the CK Lancer.** No page for these jobs was read.
- **P1871.** The factory title is an abnormal pedal position signal, but Sinspeed calls it a slip code. The factory title stays, and the owner report leaves the code out.
- **Titles for P1850, P1561, C121C, C1290, C1632, C1633, C1707, U15A2, and U15A4.** No page that gives a title was read.

## Gaps

- The CK and CM Lancer has no leak map and no owner reports.
- The 2003 to 2006 Evolution has no guides.
- The rear differential guide does not cover the Ralliart, which has a different unit.
- The Outlander PHEV has only the coil bulletin.
- The 2014-2021 and 2022-on Outlanders have no leak map.
- The Outlander V6 of 2014-2020 and the 2022-on Outlander have no fluid guide.
- A 2020 Outlander came with a 2.4 or a 3.0 V6. Until the VIN read or the user gives the engine size, Otto shows only the purge valve report and guide.
- The CVT fluid guide for the Lancer 2.0 also reaches a Ralliart that is known only as "Lancer", so its signs say that it is for the CVT and not for the Ralliart.
- No Mitsubishi page says whether CVTF-J4 is safe in a car that came with CVTF-J1, or the reverse. The guides go by year.
- The 2014 and 2015 Outlander 2.4 has no fluid guide. Its owner manual names CVTF-J4.
- Forums such as evolutionm.net, outlanderforums.com, and lancerregister.com refused the request, so no forum thread is cited.
