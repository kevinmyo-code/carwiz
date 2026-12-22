# Honda, Mazda, and Suzuki sources

Kevin asked on 2026-12-21 for researched playbooks and maker codes for his friends' cars. This page covers the Honda Civic Type R FD2, the EG6 and EK Civics with the B16 and B18, the K-series cars, the Mazda Miata, and the Suzuki Swift Sport. It holds the source of each entry, what was inferred, and what was left out. The rules for a source are in [playbook variants](playbook-variants.md) and [maker code titles](maker-codes.md).

The entries are in `shared/garage/.../playbook/` and `shared/garage/.../guide/`, in the files whose names start with `Honda`, `Mazda`, or `Suzuki`.

## What each tester car got

| Car | What Otto knows now | What is missing |
| --- | --- | --- |
| Civic Type R FD2 | Owner reports for P0011, P1009, and P2646 to P2649. The K20 leak map. Eight guides: the VTEC oil pressure switch, the VTC strainer, spark plugs, valve gaps, a valve cover leak, oil use, gearbox fluid, and the clutch bleed. | Honda never sold it in the US, so NHTSA has no bulletin. No FD2 manual page was found. The guides come from the American Civic Si manual, and their match to the FD2 is inferred. See [what the FD2 entries rest on](#what-the-fd2-entries-rest-on). |
| EG6 | An ELM327 cannot read it, so the guides carry it: blink codes, main relay, VTEC solenoid gasket, distributor, idle air valve, and valve adjustment. | No code reaches Otto. The user has to count the blinks. |
| EK with a B16 or B18 | The guides above except blink codes, 14 Honda maker playbooks, the bulletins for 1996 to 2000, owner reports, and a B-series and D-series leak map. | The Type R EK9 has no valve gap source, so the valve guide leaves it out. |
| K-series cars | Most of the bulletins below, owner reports, maker playbooks, and the guides of [the K-series pass](#the-k-series-pass-of-2026-12-22). | [What is still missing](#still-missing). |
| Miata, 1990 to 1995 | Two blink code guides, and guides for the cam angle sensor O-ring, the timing belt, and the clutch slave cylinder. | An ELM327 cannot read it. |
| Miata, 1996 on | 10 Mazda maker playbooks, 12 bulletins, 7 owner reports, a 1.8 leak map for 1999 to 2003, and guides. | The maker playbooks come from the 1999 to 2001 manual. For the 2016 and later car, bulletins only. |
| Swift Sport ZC31S | Owner reports for P0420 and the misfire codes. | No guide. No page gave steps that could be read. |
| Swift Sport ZC32S | Guides for the spark plugs and the valve clearance. | No code pattern was found. |
| Swift Sport ZC33S | Suzuki maker code titles only. | Nothing beyond content farms was found. Its fuel pump recall names no code. |

## Honda bulletins

"Manual copy" means a page on charm.li, a public third-party copy of Honda's and Acura's service manuals and bulletins. "NHTSA summary" means that no document was found, so the entry says no more than the summary does. Every NHTSA id was looked up again on 2026-12-21, and its cars and codes match the entry.

| Codes | Cars | Honda number | NHTSA id | Read at |
| --- | --- | --- | --- | --- |
| P0011 | Civic Type R 2023-2024 | 24-070 | 10253840 | [NHTSA PDF](https://static.nhtsa.gov/odi/tsbs/2024/MC-10253840-0001.pdf) |
| P0011 | Acura Integra Type S 2024, Acura Integra 2.0 2024 | 24-026 | 10253575 | [NHTSA PDF](https://static.nhtsa.gov/odi/tsbs/2024/MC-10253575-0001.pdf) |
| P0369 | Civic Type R 2023-2025 | 25-023 | 11015700 | [NHTSA PDF](https://static.nhtsa.gov/odi/tsbs/2025/MC-11015700-0001.pdf) |
| P0304 | Civic Type R 2017-2021 | 25-062 | 11024893 | [NHTSA PDF](https://static.nhtsa.gov/odi/tsbs/2025/MC-11024893-0001.pdf) |
| P0035 | Civic Type R 2017 | 18-044 | 10182986 | [NHTSA PDF](https://static.nhtsa.gov/odi/tsbs/2020/MC-10182986-0001.pdf) |
| P0087 | Civic Type R 2018-2020 | 24-029 | recall 23V-858 | [NHTSA PDF](https://static.nhtsa.gov/odi/rcl/2023/RCRIT-23V858-0069.PDF) |
| P1116 | Civic 2.0 2006-2008 | 08-035 | none found | [manual copy](https://charm.li/Honda/2008/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Controls%20-%20MIL%20ON%2FDTC%20P1116%20Is%20Set/) |
| P0420 | Civic 2.0 2006 | 08-015 | none found | [manual copy](https://charm.li/Honda/2006/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20MIL%20ON%2FDTC%20P0420%20Is%20Set/) |
| P0134, P0135, P0171, P1157 | Civic 2.0 2006-2008 | 10-062 | none found | [manual copy](https://charm.li/Honda/2008/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20MIL%20ON%2FDTC%27s%20P0134%2FP0135%2FP0171%2FP1157/) |
| P2422 | Civic 2006-2011 | 11-036 | none found | [manual copy](https://charm.li/Honda/2008/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Emissions%20-%20MIL%20ON%2FDTC%20P2422%20Set/) |
| P2646, P2647 | Acura RSX 2002-2006 | 13-009 | none found | [manual copy](https://charm.li/Acura/2002/RSX%20TYPE%20S%20L4-2.0L%20%28i-VTEC%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20-%20MIL%20ON%2C%20DTC%20P2646%20or%20P2647%20Set/) |
| P2646, P2647, P2651, P2652 | CR-V 2002-2009, Element 2003-2011, Accord 2.4 2003-2012, Civic 2.0 2002-2005 | 13-021 | 10052884 | [NHTSA PDF](https://static.nhtsa.gov/odi/tsbs/2013/SB-10052884-2696.pdf) |
| P0341 | Acura RSX 2002 | 02-035 | 10000423 | [manual copy](https://charm.li/Acura/2002/RSX%20L4-2.0L%20%28VTEC%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20MIL%20ON%2FDTC%20P0341%20Stored%20In%20Memory/) |
| P0341 | Civic 2.0 2002, CR-V 2002 | 02-041 | 10000685 | manual copy |
| P1009 | CR-V 2005-2009 | 08-089 | none found | [manual copy](https://charm.li/Honda/2005/CR-V%204WD%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20MIL%20ON%2FDTC%20P1009%20Is%20Set/) |
| P1077 | Acura RSX 2004-2006 | 05-039 | 10017990 | [manual copy](https://charm.li/Acura/2006/RSX%20L4-2.0L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20MIL%20ON%2FDTC%20P1077%20Set/) |
| P1077 | CR-V 2004-2006 | 05-052 | 10017772 | [manual copy](https://charm.li/Honda/2006/CR-V%204WD%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20MIL%20ON%2FDTC%20P1077/) |
| P0122 | Acura RSX 2002-2005 | 04-010 | 10008370 | [manual copy](https://charm.li/Acura/2002/RSX%20TYPE%20S%20L4-2.0L%20%28i-VTEC%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Controls%20-%20MIL%20ON%2FDTC%20P0122%20Set/) |
| P0122 | CR-V 2002-2004 | 04-008 | 10008369 | [manual copy](https://charm.li/Honda/2003/CR-V%204WD%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%2FFuel%20System%20-%20MIL%20ON%2FDTC%20P0122%20Set/) |
| P1163 | Acura RSX 2002 | 02-034 | 10000422 | [manual copy](https://charm.li/Acura/2002/RSX%20TYPE%20S%20L4-2.0L%20%28i-VTEC%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Controls%20-%20MIL%20ON%2FDTC%20P1163%20Stored%20In%20Memory/) |
| P1122, P1163 | Acura RSX 2002 | 01-038 | none found | [manual copy](https://charm.li/Acura/2002/RSX%20L4-2.0L%20%28VTEC%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20MIL%20ON%2FDTC%27s%20P1122%2FP1163%20Stored/) |
| P1163 | CR-V 2002-2003 | 04-013 | 10008371 | [manual copy](https://charm.li/Honda/2003/CR-V%204WD%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Controls%20-%20MIL%20ON%2FDTC%20P1163%20Is%20Stored%20In%20Memory/) |
| P0128, P1486 | Civic 1.7 2001-2002, Accord 2001 | none given | 10004966 | manual copy |
| P0116 | Acura RSX 2005-2006, Acura TSX 2006 | 06-023 | none found | [manual copy](https://charm.li/Acura/2006/RSX%20L4-2.0L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20MIL%20ON%2FDTC%20P0116%20Stored%20In%20Memory/) |
| P1172, P2A00 | Acura RSX 2005-2006 | 07-019 | none found | [manual copy](https://charm.li/Acura/2006/RSX%20L4-2.0L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Controls%20-%20MIL%20ON%2FDTC%27s%20P1172%2FP2A00%20Stored/) |
| P1172, P2A00 | Acura TSX 2004-2006 | 08-012 | none found | [manual copy](https://charm.li/Acura/2005/TSX%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Controls%20-%20MIL%20ON%2FDTC%27s%20P1172%2FP2A00%20Stored/) |
| P1457 | Acura RSX 2002 | 02-032 | none found | [manual copy](https://charm.li/Acura/2002/RSX%20L4-2.0L%20%28VTEC%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Emissions%20-%20MIL%20ON%2FDTC%20P1457%20%28EVAP%29%20Set/) |
| P1457 | Acura RSX 2002-2004 | 08-0101 | none found | [manual copy](https://charm.li/Acura/2002/RSX%20TYPE%20S%20L4-2.0L%20%28i-VTEC%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Emissions%20-%20MIL%20ON%2FDTC%20P1457%20Set/) |
| P1456 | CR-V 2002-2004, S2000 2002-2003 | 04-002 | 10011094 | [manual copy](https://charm.li/Honda/2003/CR-V%204WD%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Fuel%2FEmissions%20-%20MIL%20ON%2FDTC%20P01456%20%28EVAP%20System%29/) |
| P1298 | Civic 1.7 2001-2005, Civic 2.0 2002-2005, CR-V 2002-2004 | 05-006 | 10017631 | [manual copy](https://charm.li/Honda/2003/CR-V%204WD%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Electrical%20-%20DTC%20P1298%20Stored%20in%20ECM%2FPCM/) |
| P0171 | Accord 2003-2004, Element 2003-2004, Civic 2001-2004, CR-V 2002-2004 | none given | 10015277 | manual copy |
| P0497 | Civic 2001-2005 | none given | 10018251 | manual copy |
| P0706, P1706 | Acura RSX 2002-2005, Acura TSX 2004-2005 | none given | 10014766 | manual copy |
| P1706 | CR-V 2002-2003 | none given, recall 03V-274 | 10003047 | NHTSA summary, [recall](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=03V274000) |
| P2A00 | Accord 2.4 2003, Element 2003 | 03-027 | 10001627 | [manual copy](https://charm.li/Honda/2003/Accord%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20MIL%20ON%2FDTC%20PA200%20%28Air%20Fuel%20Ratio%29/) |
| P0302, P0303, P0339 | Accord 2.4 2008-2009 | 09-050 | none found | [manual copy](https://charm.li/Honda/2008/Accord%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20MIL%20ON%2FDTCs%20P0339%2FP0302%2FP0303/) |
| P0111, P2183 | Element 2007-2008 | 09-089 | none found | [manual copy](https://charm.li/Honda/2008/Element%204WD%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20MIL%20ON%2FDTCs%20P0111%20and%20P2183%20Stored/) |
| P0507 | Accord 2.4 2003-2004, Element 2003-2004 | 06-040 | none found | [manual copy](https://charm.li/Honda/2003/Accord%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20High%20Cold%20Start%20Idle%2FMIL%20ON%2FDTC%20P0507/) |
| P1381 | Civic 1.6 1996-2000, Accord 2.3 1998-2002 | none given | 10018467 | manual copy |
| P0301, P0302, P0303, P0304, P0420 | Civic 1.6 1996-2000 | 05-027 | 10017639 | manual copy |
| P0107, P0108 | Civic 1.6 1996-2000 | 04-004 | 10008368 | manual copy |
| P0301, P0302, P0303, P0304 | Civic 1.6 1997, del Sol 1997 | 99-011 | none found | manual copy |
| P1457 | Civic 1.6 1998-2000, Accord 1998-2002, CR-V 1998-2001, S2000 2000-2003 | 03-001 | 10000993 | [manual copy](https://charm.li/Honda/2000/Civic%20Si%202Dr%20Coupe%20L4-1595cc%201.6L%20DOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Emissions%2FEngine%20Controls%20-%20MIL%20ON%2FDTC%20P1457%20%28EVAP%29/) |
| P1457 | Acura Integra 1999-2001 | 03-001 | 10000991 | NHTSA summary |
| P0132 | Acura Integra 2000-2001 | 01-025 | none found | [manual copy](https://charm.li/Acura/2000/Integra%20GS-R%20Coupe%20L4-1797cc%201.8L%20DOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Oxygen%20Sensor%2FWiring%20-%20MIL%20ON%2FDTC%20P0132%20Set/) |
| P0172, P0301, P0302, P0303, P0304 | CR-V 1999-2001 | 03-038 | 10008524 | [manual copy](https://charm.li/Honda/1999/CR-V%20EX%204WD%20L4-1972cc%202.0L%20DOHC%20MFI/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20-%20Hard%20Start%2FPoor%20Performance%2FMIL%20ON%2FMisfire%20DTC/) |
| P1705 | Civic 1.7 2001 | 00-098 | 10129307 | [NHTSA PDF](https://static.nhtsa.gov/odi/tsbs/2014/MC-10129307-9999.pdf) |
| P0128 | Civic 2012-2013 | 13-044 | 10086661 | NHTSA summary |
| P0101 | Civic 1.8 2012-2013 | 14-031 | 10129290 | [NHTSA PDF](https://static.nhtsa.gov/odi/tsbs/2014/MC-10129290-9999.pdf) |
| P2176 | Civic 2013, Accord 2013 | 13-042 | 10115198 | [NHTSA PDF](https://static.nhtsa.gov/odi/tsbs/2015/MC-10115198-9999.pdf) |
| P0326 | Civic 2016 | 16-018 | 10106674 | NHTSA summary |
| P0455, P0456 | Civic 2012, Accord 2012-2013, CR-V 2012-2013 | 14-010 | 10129552 | [NHTSA PDF](https://static.nhtsa.gov/odi/tsbs/2014/MC-10129552-9999.pdf) |
| P0335, P0339 | Accord 2.4 2013-2016, CR-V 2015-2016 | 16-011 | 10087906 | [NHTSA PDF](https://static.nhtsa.gov/odi/tsbs/2016/SB-10087906-2280.pdf) |
| P2422 | Accord 2013-2015 | 15-010 | 10099929 | [NHTSA PDF](https://static.nhtsa.gov/odi/tsbs/2015/SB-10099929-9340.pdf) |
| P2271 | Accord 2.4 2006-2007, CR-V 2005-2006, Element 2007-2008, S2000 2006-2008 | none given | 10142447 | [NHTSA PDF](https://static.nhtsa.gov/odi/tsbs/2018/MC-10142447-9999.pdf) |
| P2271 | Acura TSX 2007-2008 | none given | 10142451 | [NHTSA PDF](https://static.nhtsa.gov/odi/tsbs/2018/MC-10142451-9999.pdf) |
| P0111, P0128, P2183, P2185 | Accord 2006-2007, Civic 2006-2007 | none given | 10024896 | NHTSA summary |

Acura 01-038 has no NHTSA id here. The communication that looked like it, 10002789, carries another number.

The driveway tests for P0122, P1116, P1706 on the RSX and TSX, P0132, P0128, and P2183 are ordinary checks in our own words. The bulletins give dealer tool steps.

## Honda maker playbooks

The causes, the order of checks, and the resistances come from Honda's code charts, read as manual copies for the 2000 Civic Si, the 2002 RSX, the 2003 Civic Si, the 2003 CR-V, the 2005 TSX, and the 2010 Civic Si. The oil level advice for P1259 also comes from [Motor, August 2010](https://www.motor.com/magazine/pdfs/082010_04.pdf).

| Codes | Cost source |
| --- | --- |
| P1259 | [RepairPal, VTC solenoid](https://repairpal.com/estimator/honda/crosstour/variable-valve-timing-control-solenoid-replacement-cost), 675 to 982. The low end is oil. |
| P1077, P1078 | [YourMechanic, runner control](https://www.yourmechanic.com/estimates/honda/cr-v/intake-manifold-runner-control-replacement), 260 on average and up to 1,325 on the RSX. |
| P1297, P1298 | [2CarPros](https://2carpros.com/questions/1298-code), 25 for the detector and 200 for the fuse box. [Cararac](https://cararac.com/blog/honda-eld-symptoms-and-solutions.html), 300 to 450. |
| P1361, P1362, P1381, P1382 | [YourMechanic, distributor](https://www.yourmechanic.com/estimates/honda/civic/distributor-replacement), up to 1,318. |
| P1607 | [J.D. Power](https://www.jdpower.com/cars/shopping-guides/how-much-should-a-car-battery-cost), 100 to 200 for a battery. [Bruiser's](https://bruisers.com/repairs/Engine%20Control%20Module/Honda/Civic), 300 to 1,000 for a computer repair and up to 1,500 for the part. [RepairPal](https://repairpal.com/estimator/honda/crx/powertrain-control-module-replacement-cost), 1,408 to 1,448. |
| P1705, P1706 | YourMechanic, transmission position sensor switch, 131 on a Civic and up to 1,198 on a CR-V. |
| The rest | The range of the generic playbook for the same repair, in [playbook sources](playbook-sources.md). |

## Mazda

The Miata bulletins cite their own numbers and NHTSA ids in `MazdaVariants.kt`. Three older ones were read as copies on [miata.net](https://miata.net/garage/tsb/s004_97.html) and mazdas247.com. Emission recall 1003E was read as an NHTSA summary only.

The maker playbooks come from the diagnosis pages of [Mazda's 1999 to 2001 manual](https://www.mellens.net/mazda/Mazda-Miata-1999-2001.pdf). The generator cost is from [RepairPal](https://repairpal.com/estimator/mazda/miata/alternator-replacement-cost), 416 to 656. The other costs are the ranges of the generic playbooks.

The oil flow owner report covers P0012 only. [Mazda's P0011 chart](https://charm.li/Mazda/2001/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P0011/) names the opposite fault, a cam that sits too early, and lists no oil cause.

## Suzuki

The code titles come from four Suzuki manuals. The owner reports come from the Swift Sport owners' club and TriniTuner. The manual pages are images, so no cause or test could be read for a Suzuki maker playbook.

## Repair guides

The job times are estimates.

| Id | Cars | Source | What the source confirmed |
| --- | --- | --- | --- |
| `honda-obd1-blink-codes` | Civic 1992-1995, del Sol 1993-1995 | [1995 Civic manual, manual copy](https://charm.li/Honda/1995/Civic%20Coupe%20L4-1.6L%20SOHC%20%28VTEC%29/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Reading%20and%20Clearing%20Diagnostic%20Trouble%20Codes/Reading%20Diagnostic%20Trouble%20Codes/) | The connector place, the long and short blinks, the code list, the checks for codes 21 and 22, and the BACK UP fuse. Looking on both sides of a right-hand drive car is inferred. |
| `honda-vtec-solenoid-gasket` | Civic and del Sol 1.6 to 2000, Civic Type R 1997-2000, Integra 1992-2001 | [Motor, August 2010](https://www.motor.com/magazine/pdfs/082010_04.pdf) | The gasket with its screen, the figure-eight gasket, the switch O-ring, and no silicone. It names no model years, so the car list is inferred. |
| `honda-distributor-igniter` | The same cars, and the 1998-2002 Accord 2.3 | [Motor, January 2008](https://www.motor.com/magazine/pdfs/012008_04.pdf) | The loose igniter terminals, the gentle crimp, the coil screws, and the coil shield. The Integra, the Type R, and the 1992-1995 cars are inferred from the same distributor design. |
| `honda-main-relay-no-start` | Civic 1992-2000 | [2000 Civic manual, manual copy](https://charm.li/Honda/2000/Civic%20EX%20Coupe%20L4-1590cc%201.6L%20SOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Main%20Relay%20%28Computer%2FFuel%20System%29/Testing%20and%20Inspection/) | The three bench tests and the warning about the numbers on the relay. The 1992-1995 relay numbers differ, so the guide does not give them. |
| `honda-idle-air-valve-cleaning` | The VTEC solenoid gasket cars | [Motor, June 2000](https://www.motor.com/magazine/pdfs/062000_07.pdf) | The two-wire valve, its screen, the tape test, and cleaner into the passage at 2,000 to 2,500 rpm. |
| `honda-b-series-valve-adjustment` | Civic and del Sol 1.6 twin cam VTEC, Integra 1.8 twin cam VTEC | [2000 Civic Si manual, manual copy](https://charm.li/Honda/2000/Civic%20Si%202Dr%20Coupe%20L4-1595cc%201.6L%20DOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Maintenance/Tune-up%20and%20Engine%20Performance%20Checks/Valve%20Clearance/Adjustments/) | The gaps, the cold engine limit, the cylinder order, and the torques. The 1995 del Sol and 2000 Integra GS-R pages give the same gaps, and [honda-tech owners](https://honda-tech.com/forums/honda-civic-del-sol-1992-2000-1/valve-adjustment-jdm-b16a-3358843-printthread/) give them for the Japanese B16A. |
| `honda-k20-vtec-pressure-switch` | Civic Si 2006-2011, Civic Type R 2006-2011 | [2010 Civic Si manual, manual copy](https://charm.li/Honda/2010/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Timing%20Components/Variable%20Valve%20Timing/Variable%20Valve%20Timing%20Pressure%20Switch/Service%20and%20Repair/) | The steps and the torques of 22 and 12 newton meters. |
| `honda-k20-vtc-strainer` | Civic Si 2006-2011, Civic Type R 2006-2011 | [2010 Civic Si manual, manual copy](https://charm.li/Honda/2010/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1009/DTC%20Troubleshooting/) | The order of checks for P1009 and the torques. The page gives no torque for the strainer cover. |
| `miata-blink-codes-1990-1993` | Miata 1990-1993 | [miata.net](https://miata.net/garage/faultcodes.html) | The terminals, the flash pattern, and the code list. |
| `miata-blink-codes-1994-1995` | Miata 1994-1995 | [1994 Mazda manual](https://www.mellens.net/mazda/Mazda-Miata-1994/tests_with_codes.pdf) | The same for 1994, with the codes that changed. The 1995 car rests on a second miata.net page. |
| `miata-cam-angle-sensor-o-ring` | Miata 1990-1997 | [miata.net](https://www.miata.net/garage/cas_oring.html) | The O-ring size, the 12 millimeter bolt, and the marks that keep the timing. |
| `miata-coil-pack-1999-2000` | Miata 1999-2000 | [miata.net](https://miata.net/garage/coilpack.html) | The steps and the rough idle in the first ten minutes. |
| `miata-timing-belt-1-8` | Miata 1.8, 1994-2005 | [1994 Mazda manual](https://charm.li/Mazda/1994/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Timing%20Components/Timing%20Belt/Service%20and%20Repair/Timing%20Belt%20Removal%20and%20Installation/) | The marks, the tension steps, the torques, and the belt deflection. The 2001 and later oil control valve parts have their own torques, so the guide sends the user to the factory manual. |
| `miata-clutch-slave-cylinder` | Miata 1994-1997 | [revlimiter.net](https://revlimiter.net/blog/2013/01/miata-clutch-master-slave-cyl) | The two bolts, the flare nut wrench, and the bleeding steps. |
| `mx5-nc-spark-plugs` | MX-5 2.0, 2006-2008 | [2008 Mazda workshop manual](https://2008-mx-5-wiring-diagram-and-workshop-manual.pages.dev/src/g5w01/html/id011845800400.html) | The steps and 10 to 14 newton meters. The gap is not adjusted. |
| `mx5-nc-soft-top-drains` | MX-5 2006-2009, soft top | [Mazda bulletin 09-046/10](https://www.miata.net/garage/tsb/09-046-10.pdf) | The clogged drains, the cleaning steps, and the warning against compressed air. |
| `swift-sport-zc32s-spark-plugs` | Swift Sport 2012-2017 | [iFixit](https://www.ifixit.com/Guide/2010+2011+2012+2013+2014+2015+2016+2017+Suzuki+Swift+Spark+Plugs+Replacement/150670) | The steps, the 1.0 to 1.1 millimeter gap, and 25 newton meters. |
| `swift-sport-zc32s-valve-clearance` | Swift Sport 2012-2017 | [Swift Sport owners' club](https://www.sssoc.co.uk/forum/topic/valve-clearance-adjustment/) | The gaps and the wheel method of turning the engine. |

## Facts from other pages

The [second pass of the fact-check](fact-check-2026-12-21.md#entries-that-landed-the-same-day) added these facts, or corrected what the first source said.

| Entry | Fact | Page |
| --- | --- | --- |
| `honda-distributor-igniter`, `honda-main-relay-no-start` | Recall 02V-120 replaces a worn ignition switch, which can stall the 1998-2000 Civic and the 1998-1999 Accord. | [NHTSA](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=02V120000) |
| `honda-vtec-solenoid-gasket` | The distributor's position sets the ignition timing. It goes back with a new oiled O-ring, at 24 newton meters. | [1995 Civic manual](https://charm.li/Honda/1995/Civic%20Coupe%20L4-1.6L%20SOHC%20%28VTEC%29/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Distributor/Service%20and%20Repair/Installation/), [2000 Civic Si drawing](https://charm.li/Honda/2000/Civic%20Si%202Dr%20Coupe%20L4-1595cc%201.6L%20DOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Cylinder%20Head%20Assembly/Diagrams/) |
| `honda-idle-air-valve-cleaning`, Integra P0505 | Two coolant hoses run to the valve, so the engine cools for two hours first. New O-rings, and 22 newton meters. | [honda-tech](https://honda-tech.com/zerothread?id=1575913), [2000 Civic Si manual](https://charm.li/Honda/2000/Civic%20Si%202Dr%20Coupe%20L4-1595cc%201.6L%20DOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Intake%20Manifold/Service%20and%20Repair/) |
| `honda-b-series-valve-adjustment` | Liquid gasket at the eight corners, 9.8 newton meters, and a 30 minute wait. | [2000 Civic Si manual](https://charm.li/Honda/2000/Civic%20Si%202Dr%20Coupe%20L4-1595cc%201.6L%20DOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Cylinder%20Head%20Assembly/Service%20and%20Repair/Cylinder%20Head%20Installation/) |
| Guides that take the battery cable off | The factory radio can lock without its code. | [Mazda 1994](https://charm.li/Mazda/1994/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Service%20Precautions/Audio%20Anti-Theft%20System%20Deactivation/) |
| `miata-blink-codes-1994-1995` | Hold the brake pedal for 20 seconds with the cable off, then run the warm engine at 2,000 rpm for three minutes. The Mitchell page says 5 seconds. | [Mazda 1994](https://charm.li/Mazda/1994/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Reading%20and%20Clearing%20Diagnostic%20Trouble%20Codes/Without%20Scan%20Tool/) |
| `miata-cam-angle-sensor-o-ring` | 14 to 18 foot pounds. | [Mazda 1994](https://charm.li/Mazda/1994/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Crankshaft%20Position%20Sensor/Service%20and%20Repair/) |
| `miata-coil-pack-1999-2000` | 14 to 18 foot pounds. Recall 98V-066 for the 1999 car's injector wires. | [Mazda 1999](https://charm.li/Mazda/1999/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Ignition%20Coil/Service%20and%20Repair/), [NHTSA](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=98V066000) |
| `miata-clutch-slave-cylinder` | Bolts 16 to 22 newton meters, line 13 to 21. Both come from the 1999 figure. | [Mazda 1999](https://charm.li/Mazda/1999/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Clutch/Clutch%20Hydraulic%20System/Clutch%20Slave%20Cylinder/Service%20and%20Repair/Removal%2FInstallation/) |
| `miata-timing-belt-1-8` | The coolant steps, the small bolt torques, and the crank sensor gap. The Mitchell copy that the guide used first swaps the cam marks and the two turn counts, but its own drawings agree with Mazda. | [Mazda 1999](https://charm.li/Mazda/1999/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Timing%20Components/Timing%20Belt/Service%20and%20Repair/), [Mazda 2001](https://charm.li/Mazda/2001/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Timing%20Components/Timing%20Belt/Service%20and%20Repair/Timing%20Belt%20Removal/), [coolant](https://charm.li/Mazda/1999/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Cooling%20System/Coolant/Service%20and%20Repair/), [drive belts](https://charm.li/Mazda/1999/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Drive%20Belts%2C%20Mounts%2C%20Brackets%20and%20Accessories/Drive%20Belt/Testing%20and%20Inspection/) |
| `mx5-nc-spark-plugs` | Each coil has a bolt, at 6 to 9.5 newton meters. With the battery cable off, the stability control loses its steering angle and needs a reset. | [Mazda 2008, coils](https://2008-mx-5-wiring-diagram-and-workshop-manual.pages.dev/src/g5w01/html/id011845800200.html), [Mazda 2008, reset](https://2008-mx-5-wiring-diagram-and-workshop-manual.pages.dev/src/g5w04/html/id041500801800.html) |
| `swift-sport-zc32s-valve-clearance` | Cover bolts 8 newton meters, new plug hole gaskets, and sealant at the timing chain cover. The page covers the M13 engine of the same family. The owner's post says 10. | [Suzuki Jimny manual](https://www.manualslib.com/manual/816683/Suzuki-Jimny.html?page=498) |
| P0087, Civic Type R | Recall 23V-858 takes in the 2018 to 2020 cars, and cars whose pump was replaced before. | [NHTSA recall report](https://static.nhtsa.gov/odi/rcl/2023/RCLRPT-23V858-5888.PDF) |
| P1706, CR-V | Recall 03V-274: the lever may not reach Park, and the car can roll. | [NHTSA](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=03V274000) |
| P1381, Civic and Accord | With the four-pin plug off, the alternator does not charge. | [Motor, May 2011](https://www.motor.com/magazine/pdfs/052011_04.pdf) |
| P1167, 2000 to 2002 Passport | The exhaust stays rich with the fuel cut off. The chart checks the sensor signal, then the fuel pressure, and names the injectors and the fuel pump. | [Honda 2001](https://charm.li/Honda/2001/Passport%20EX%202WD%20V6-3165cc%203.2L%20DOHC%20MFI/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1167/) |
| P1381, 1998 and 1999 Passport and Acura SLX | The engine computer gets no signal from the ABS computer. | [Honda 1999](https://charm.li/Honda/1999/Passport%20EX%202WD%20V6-3.2L%20DOHC%20%286VD1%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1381/) |
| P1508 and P1509, 1996 to 1999 Passport and Acura SLX | The idle stays too low or too high. The pages name a vacuum leak, a blocked intake, and dirt in the valve's passage. | Honda 1999, [P1508](https://charm.li/Honda/1999/Passport%20EX%202WD%20V6-3.2L%20DOHC%20%286VD1%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1508/) and [P1509](https://charm.li/Honda/1999/Passport%20EX%202WD%20V6-3.2L%20DOHC%20%286VD1%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1509/) |
| P1607 | A low battery alone can set it. | [2003 Civic Si chart](https://charm.li/Honda/2003/Civic%20Si%20L4-1998cc%202.0L%20DOHC%20EP3%20%28i-VTEC%29%20PGMFI/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1607/) |
| P1345, Miata | A dirty cam sensor and a faulty crank sensor are on Mazda's list. The crank sensor gap is 0.5 to 1.5 millimeters. | [Mazda 2001](https://charm.li/Mazda/2001/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1345/), [Mazda 1999, P0335](https://charm.li/Mazda/1999/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P0335/) |
| P1631, Miata | A broken drive belt is on Mazda's list. The same belt turns the water pump. | [Mazda 2001](https://charm.li/Mazda/2001/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1631/), [miata.net](https://www.miata.net/garage/Miata%20NB%2099-05%20Belt%20Guide.pdf) |
| P1633, Miata | More than 16 volts at the battery, or 18 to 18.5 from the generator. | [Mazda 1999](https://charm.li/Mazda/1999/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1633/), [Mazda 2001](https://charm.li/Mazda/2001/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1633/) |
| P1633, Protege and MPV | More than 15.9 or 16 volts at the battery, or 18.5 from the generator. | [2001 Protege](https://charm.li/Mazda/2001/Protege%20ES%20L4-2.0L%20DOHC/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1633/), [2001 MPV](https://charm.li/Mazda/2001/MPV%20ES%20V6-2.5L%20DOHC/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1633/) |
| P1633, 626, Tribute, and B-Series | The memory of the engine computer lost its battery feed. On the 626, less than 10 volts for 20 seconds, for example from a blown ROOM fuse. | [2000 626](https://charm.li/Mazda/2000/626%20ES%20L4-2.0L%20DOHC/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1633/), [2005 Tribute](https://charm.li/Mazda/2005/Tribute%202WD%20V6-3.0L%20DOHC/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1633/), [2001 B4000](https://charm.li/Mazda/2001/B4000%20DS%20Cab%20Plus%204%202WD%20V6-4.0L%20SOHC/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1633/) |
| P061B, P2096, P2097, P0524, 2019 MX-5 | Recall 21V-875 for a fuel pump that can fail and stall the car. | [NHTSA recall report](https://static.nhtsa.gov/odi/rcl/2021/RCLRPT-21V875-1378.PDF) |
| Misfires, ZC31S | Two coils, each shared by two cylinders. | [Haltech](https://support.haltech.com/portal/en/kb/articles/m16a-engine) |

## Leak maps

- **B-series and D-series.** The spots come from Honda's P0505 chart and PCV page for the 2000 Civic Si, and from two honda-tech threads. The water mist check is a plain substitute for the cleaner that owners spray, because cleaner can catch fire on a hot engine.
- **Mazda BP 1.8, 1999 to 2003.** The PCV and purge checks come from Mazda's manual, and the intake hose from two owners' club threads. The map stops at 2003, before the turbo Mazdaspeed car.
- **K20 and K24.** The Civic Si and the Civic Type R rows are inferred from the shared engine.

## The K-series pass of 2026-12-22

This pass covers the 2002 to 2015 Civic Si, the Civic Type R FD2, the RSX, the TSX, and the four-cylinder Accord, CR-V, and Element. All manual pages are manual copies of American books.

### What the FD2 entries rest on

No English or Japanese page of the FD2 workshop manual was found. Every step and figure that a Type R gets in these guides comes from the American Civic Si manual, and each guide says so. Two pages are about the FD2 itself:

- [Honda's 2007 press book](https://www.honda.co.jp/factbook/auto/CIVIC_TYPE_R/200703/04.html) gives heat range 7 iridium plugs and hydraulic power steering. The American Civic Si has electric steering, so do not carry its drive belt or steering facts over.
- [Best Car](https://bestcarweb.jp/?p=1676296) spoke with a Japanese shop that specializes in the FD2. The shop changes the clutch fluid first when the clutch feels bad, then checks the slave and master cylinders. It warns that gearbox oil that is too thick damages the gearbox. It plans an early engine rebuild for a car that uses 0.5 to 1 liter of oil in 1,000 kilometers.

The FD2 valve gaps are inferred. The American Civic Si (K20Z3) and RSX Type S (K20A2 and K20Z1) manuals give 0.21 to 0.25 millimeters for the intake and 0.25 to 0.29 for the exhaust. [Owners of the European FN2 Type R](https://type-r-owners.co.uk/forums/showthread.php?p=1405260) use the same gaps. The FD2 has its own camshafts, and no page that names its K20A was found.

### Guides

| Id | Cars | Sources | What they confirmed |
| --- | --- | --- | --- |
| `honda-k20-spark-plugs` | Civic Si 2006-2011, Civic Type R 2006-2011 | Civic Si manuals for [2010](https://charm.li/Honda/2010/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Maintenance/Tune-up%20and%20Engine%20Performance%20Checks/Spark%20Plug/Service%20and%20Repair/), [2006](https://charm.li/Honda/2006/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Spark%20Plug/Testing%20and%20Inspection/), and [2011](https://charm.li/Honda/2011/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Spark%20Plug/Service%20and%20Repair/) | The steps, the anti-seize, the gap of 1.0 to 1.1 millimeters, and the part numbers. The torque is 18 newton meters in the 2006, 2008, and 2009 books and 25 in the 2010 and 2011 books. |
| `honda-k20-valve-adjustment` | The same, and the RSX 2002-2006 | [2010 Civic Si](https://charm.li/Honda/2010/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Maintenance/Tune-up%20and%20Engine%20Performance%20Checks/Valve%20Clearance/Adjustments/), [2002 RSX](https://charm.li/Acura/2002/RSX%20TYPE%20S%20L4-2.0L%20%28i-VTEC%29/Repair%20and%20Diagnosis/Maintenance/Tune-up%20and%20Engine%20Performance%20Checks/Valve%20Clearance/Adjustments/), [2006 RSX](https://charm.li/Acura/2006/RSX%20L4-2.0L/Repair%20and%20Diagnosis/Maintenance/Tune-up%20and%20Engine%20Performance%20Checks/Valve%20Clearance/Adjustments/) | The gaps, the cold limit, the marks, the cylinder order, and the nut torques. The base RSX has the wider exhaust gap and 14 newton meters on the exhaust nuts. The [cover page](https://charm.li/Honda/2010/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Cylinder%20Head%20Assembly/Valve%20Cover/Service%20and%20Repair/Cylinder%20Head%20Cover%20Installation/) gives the four sealant spots, the nut order, and the waits. The RSX cover gets 9.8 newton meters. Taking the plugs out first is inferred. |
| `honda-valve-cover-oil-leak` | Civic Si, Accord 2.4, and Element 2006-2010, CR-V 2007-2010, Civic Type R 2006-2011 | [Honda 10-075](https://charm.li/Honda/2008/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20-%20Oil%20Leaks%20At%20The%20Cylinder%20Head%20Cover/) | The paint in the groove, the leak spot, and the sanding. The bulletin covers all cars to 2009 and early 2010 cars. The Type R is inferred. |
| `honda-civic-side-engine-mount-check` | Civic 2006-2010 | [Honda 06-060](https://charm.li/Honda/2008/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20-%20Rattles%20From%20Right%20Front%20Of%20Vehicle/), [09-005](https://charm.li/Honda/2008/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Suspension%20-%20Rear%20Suspension%20Thump%2FKnock%2FClunk/), [09-028](https://charm.li/Honda/2008/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Steering%20-%20Front%20End%20Pop%2FClunk%2FClick%20On%20Turns/) | The torn or leaking mount, the bump stop in the rear shock, and the loose steering gearbox bolts. Squeezing the rear dust cover without a lift is inferred. |
| `honda-k-series-oil-use-check` | Accord 2.4 2008-2011, TSX 2.4 2009-2010, Civic Si 2012, Civic Type R 2007-2010 | [Honda 12-087](https://charm.li/Honda/2008/Accord%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20-%20Unusually%20High%20Oil%20Consumption%2C%20Low%20Oil%20Light%20ON/), [Acura 13-006](https://charm.li/Acura/2010/TSX%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20-%20Excessive%20Oil%20Consumption/), [Honda 12-069](https://charm.li/Honda/2012/Civic%20Si%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20-%20Excessive%20Oil%20Consumption/), and the updates [11-049](https://charm.li/Honda/2008/Accord%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Recalls/Emissions/Recall%20-%20ECM%20Update%20For%20Fuel%20Injector%20And%20VCT%20Timing/) and [11-021](https://charm.li/Acura/2010/TSX%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Recalls/Recall%20-%20%20ECM%20Update%20For%20VTC%20and%20Fuel%20Injector%20Timing/) | The sticking oil rings, the causes, the punch marks, and the repair with pistons and rings. [Best Car](https://bestcarweb.jp/?p=1676296) gives the Type R figure and its 10W-40 oil. The way to keep a log is ordinary practice in our own words. |
| `honda-k20-manual-gearbox-fluid` | Civic Si 2002-2011, Civic Type R 2006-2011, RSX 2002-2006 | [2010 Civic Si](https://charm.li/Honda/2010/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Manual%20Transmission%2FTransaxle/Fluid%20-%20M%2FT/Service%20and%20Repair/), [2003 Civic Si](https://charm.li/Honda/2003/Civic%20Si%20L4-1998cc%202.0L%20DOHC%20EP3%20%28i-VTEC%29%20PGMFI/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Manual%20Transmission%2FTransaxle/Fluid%20-%20M%2FT/Service%20and%20Repair/), [2006 RSX](https://charm.li/Acura/2006/RSX%20L4-2.0L/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Manual%20Transmission%2FTransaxle/Fluid%20-%20M%2FT/Service%20and%20Repair/), [Best Car](https://bestcarweb.jp/?p=1676296) | The fluid, 1.5 liters, the level at the filler hole, new washers, and both torques. |
| `honda-six-speed-third-gear-grind` | Civic Si 2006-2008, RSX 2002-2006 | [Honda 08-020](https://charm.li/Honda/2008/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/M%2FT%20-%20Grinds%2FHard%20To%20Shift%20Into%2FPops%20Out%20Of%203rd%20gear/), [Acura 08-018](https://charm.li/Acura/2006/RSX%20L4-2.0L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/M%2FT%20-%20Grinds%20In%2FPops%20Out%20Of%2FHard%20to%20Shift%20Into%203rd%20Gear/) | The symptoms, the cause, the comparison with a good car, and the repair. The check for a clutch fault first is inferred. |
| `honda-k20-clutch-bleed` | Civic Si 2006-2011, Civic Type R 2006-2011 | [2010 Civic Si](https://charm.li/Honda/2010/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Clutch/Clutch%20Hydraulic%20System/Service%20and%20Repair/), [Best Car](https://bestcarweb.jp/?p=1676296) | The steps, the fluid, the wood block, and 8 newton meters on the bleeder. |
| `crv-rear-differential-fluid` | CR-V 2002-2007 with four-wheel drive | [Honda 07-024](https://charm.li/Honda/2004/CR-V%204WD%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Drivetrain%20-%20Rear%20Differential%20Moaning%2FGroaning%20On%20Turns/), fluid pages for [2003](https://charm.li/Honda/2003/CR-V%204WD%20L4-2.4L/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Differential%20Assembly/Fluid%20-%20Differential/Service%20and%20Repair/) and [2008](https://charm.li/Honda/2008/CR-V%204WD%20L4-2.4L/Repair%20and%20Diagnosis/Transmission%20and%20Drivetrain/Differential%20Assembly/Fluid%20-%20Differential/Service%20and%20Repair/) | The groan, the fluid, the amounts, and the second change after the clutches are run in. The guide leaves that run to a shop, because all four wheels turn under power. |

Existing guides that changed:

- `k24-spark-plugs` said to fit the plugs dry. Honda's [2008 Accord page](https://charm.li/Honda/2008/Accord%20L4-2.4L/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Spark%20Plug/Testing%20and%20Inspection/) puts anti-seize on the threads and still gives 18 newton meters, so the guide follows Honda. Its upper gap limit is now Honda's 0.043 inches.
- `k24-valve-adjustment` left out the liquid gasket at the four spots, the cover torque, and the three hour wait. It now has them, from the [2004 Accord page](https://charm.li/Honda/2004/Accord%20L4-2.4L/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/Engine/Cylinder%20Head%20Assembly/Valve%20Cover/Service%20and%20Repair/Cylinder%20Head%20Cover%20Installation/). It also fits the 2003 to 2008 CR-V and Element. Honda's manuals give those cars the same gaps and nut torques. The 2003 to 2006 CR-V cover gets 9.8 newton meters.
- `k24-vtc-actuator` also fits the 2009 and 2010 TSX, from [Acura 10-024](https://charm.li/Acura/2010/TSX%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20-%20%20Rattles%20On%20Cold%20Start-Up/). Its steps and torques match Honda's bulletin. It covers all 2009 cars and early 2010 cars.

### Bulletins

| Codes | Cars | Honda number | NHTSA id | Read at |
| --- | --- | --- | --- | --- |
| P0420 | Element 2005-2006 | 08-002 | none found | [manual copy](https://charm.li/Honda/2005/Element%204WD%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Controls%20-%20MIL%20ON%2FDTC%20P0420%20Stored/) |
| P0606 | Accord 2.4 2003-2004, Element 2003-2004 | 04-048 | 10011250 | [manual copy](https://charm.li/Honda/2004/Accord%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Controls%20-%20MIL%20ON%2FDTC%20P0606%20Stored/), and [Honda's tip on jump starts](https://charm.li/Honda/2004/Accord%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Battery%20-%20Jump%20Starting%20W%2F%20Key%20On%20Can%20Set%20DTC%20P0606/) |
| P0606 | Civic 2006-2008 | A15120C | 10099946 | [NHTSA PDF](https://static.nhtsa.gov/odi/tsbs/2015/MC-10099946-9340.pdf) |
| P0962, P0963, P0966, P0967, P0970, P0971 | Accord 2.4 2008, and CR-V, Civic 1.8, Odyssey, Pilot, and Ridgeline 2007-2008 | 09-047 | none found | [manual copy](https://charm.li/Honda/2008/CR-V%204WD%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Controls%20-%20MIL%20ON%2FMultiple%20DTCs%20Set/) |
| P0706, P1706 | CR-V 2004-2005, Civic 2004-2005 | 05-058 | 10017771 | [manual copy](https://charm.li/Honda/2004/CR-V%204WD%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/A%2FT%20Controls%20-%20MIL%20ON%2FDTC%27s%20P0706%20or%20P1706/) |

The wiring check before the computer in the 09-047 entry is our own. The bulletin goes straight to a new computer. Bulletins 08-002, 09-047, and 05-058 cover only automatic or only manual cars, and Otto cannot match on the gearbox, so each entry names it.

### Valve gaps by car

All intake gaps are 0.21 to 0.25 millimeters, measured cold. The exhaust gap differs.

| Exhaust gap | Cars whose manual was read |
| --- | --- |
| 0.25 to 0.29 | Civic Si 2006 to 2011, RSX Type S 2002 and 2006, TSX 2005, 2008, and 2010, Accord 2.4 2008, CR-V 2010 |
| 0.28 to 0.32 | Civic Si 2003, base RSX 2002 and 2006, Accord 2.4 2003, 2004, and 2007, CR-V 2003 to 2008, Element 2003 to 2008 |

The TSX has no valve guide, because its exhaust nut torque changes from 20 newton meters in 2005 to 14 in 2008.

### Left out of this pass

- Honda 09-043, a heavy steering wheel with EPS codes 32-09 and 61-04 on the Civic. An ELM327 does not read those codes.
- Honda 08-032, the wrong rocker shaft in 24 cars of 2008. It is too few cars.
- Honda 02-002, a squeaking clutch pedal on the 2002 to 2004 Civic Si. The picture with its cars was not read.
- Honda 09-084 and 09-002, oil pump whine on the 2008 Accord and CR-V, and 07-057, low power on the 2008 Accord. They are shop repairs.
- Honda 09-023, cracked front arm bushings on the Element, 10-020, rear brake grind on the CR-V, and 04-005, a loose mount bracket on the CR-V. Each has a source and would make a good next guide.
- Honda 12-027 and 12-041, software fixes for stalls and a flat battery on the 2012 Civic Si.
- The drive belt and the thermostat of the Civic Si. The pages were read, but the FD2's belt also drives its steering pump.
- The K20 leak map for the RSX and the 2002 to 2005 Civic Si. Honda's P0171 charts for them name only the purge valve, so nothing confirms the other spots.

### Still missing

- Any FD2 workshop manual page: plug torque, valve gaps, and fluid amounts.
- Common owner-reported faults of the FD2. The forum pages found were blocked or gave no confirmed cause.
- The 2013 to 2015 Civic Si. Only the 2012 car was read.

## Left out

- Honda P1758, P1786, P16F7, and P154A, because no title was read.
- NHTSA 10015291, which links P1009 and P2649 to the VTEC oil pressure switch. Honda's own tip names only P2646 and P2647, and its charts for the other two never check the switch.
- Honda P0325, because four owner threads ended with no confirmed cause.
- Honda bulletins 12-052, 06-051, 08-087, and 02-028. Each has a source, but the faults are rare or on cars outside this list.
- D-series valve gaps. They have a source. The gaps are 0.18 to 0.22 millimeters for the intake and 0.23 to 0.27 for the exhaust.
- Mazda 10085422 and 10091809. NHTSA lists the MX-5, but the documents cover the Mazda3, CX-5, and Mazda6.
- Mazda 10020206 for P0012 on the 2001 and 2002 Miata, because its summary gives no cause and no fix.
- Mazda P1200 on the 2016 and later MX-5, because one owner's story is not a pattern.
- Suzuki P1622, because two manuals disagree.
