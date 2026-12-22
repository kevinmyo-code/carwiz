# Honda, Mazda, and Suzuki sources

Kevin asked on 2026-12-21 for researched playbooks and maker codes for his friends' cars. This page covers the Honda Civic Type R FD2, the EG6 and EK Civics with the B16 and B18, the K-series cars, the Mazda Miata, and the Suzuki Swift Sport. It holds the source of each entry, what was inferred, and what was left out. The rules for a source are in [playbook variants](playbook-variants.md) and [maker code titles](maker-codes.md).

The entries are in `shared/garage/.../playbook/` and `shared/garage/.../guide/`, in the files whose names start with `Honda`, `Mazda`, or `Suzuki`.

## What each tester car got

| Car | What Otto knows now | What is missing |
| --- | --- | --- |
| Civic Type R FD2 | Owner reports for P0011, P1009, and P2646 to P2649. The K20 leak map. Two guides: the VTEC oil pressure switch and the VTC strainer. | Honda never sold it in the US, so NHTSA has no bulletin. No English FD2 manual page was found. Both guides come from the 2010 Civic Si manual, and their match to the FD2 is inferred. |
| EG6 | An ELM327 cannot read it, so the guides carry it: blink codes, main relay, VTEC solenoid gasket, distributor, idle air valve, and valve adjustment. | No code reaches Otto. The user has to count the blinks. |
| EK with a B16 or B18 | The guides above except blink codes, 14 Honda maker playbooks, the bulletins for 1996 to 2000, owner reports, and a B-series and D-series leak map. | The Type R EK9 has no valve gap source, so the valve guide leaves it out. |
| K-series cars | Most of the bulletins below, owner reports, and maker playbooks. | |
| Miata, 1990 to 1995 | Two blink code guides, and guides for the cam angle sensor O-ring, the timing belt, and the clutch slave cylinder. | An ELM327 cannot read it. |
| Miata, 1996 on | 10 Mazda maker playbooks, 12 bulletins, 7 owner reports, a 1.8 leak map for 1999 to 2003, and guides. | The maker playbooks come from the 1999 to 2001 manual. For the 2016 and later car, bulletins only. |
| Swift Sport ZC31S | Owner reports for P0171, P0420, and the misfire codes, 2 Suzuki maker playbooks, 5 guides from the factory manual, and one oil leak spot. | A real read of a Japanese car. |
| Swift Sport ZC32S | Suzuki's own finding for P0841 and P0965 on the CVT, and guides for the spark plugs, the valve clearance, the gearbox oil, and the CVT. | No engine code pattern was found. |
| Swift Sport ZC33S | 5 guides: spark plugs, oil change, gearbox oil, low boost, and recalls. | No code pattern. Its fuel pump recall names no code. |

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

The code titles come from four Suzuki manuals. The first owner reports come from the Swift Sport owners' club and TriniTuner.

On 2026-12-22 a readable copy of the factory manual turned up. [The RS416 manual](https://swifttribe.net/wp-content/uploads/2018/02/RS416_Swift_Manual.pdf) covers the export ZC31S and is the same book as the picture copy on ManualsLib. Page numbers below are pages of that PDF. The specs of the two later cars come from Suzuki Japan's own owner's manuals: [ZC32S, June 2015](https://www.suzuki.co.jp/car/owners_manual/data/pdf/Web99011-71L32-000.pdf), [ZC33S, September 2017](https://www.suzuki.co.jp/car/owners_manual/data/pdf/Web99011-52R05-000.pdf), [ZC33S, August 2022](https://www.suzuki.co.jp/car/owners_manual/data/pdf/Web99011-79S12-000.pdf), and [ZC33S, March 2025](https://www.suzuki.co.jp/car/owners_manual/data/pdf/Web99011-79S30-000.pdf). That site refuses a download that sends no referrer.

### Suzuki codes

| Codes | Kind | Source | What the source confirmed |
| --- | --- | --- | --- |
| P1510 | Maker playbook | RS416 manual, pages 193, 194, and 1207 | The backup power feed, the 15 amp RADIO fuse and what else it feeds, and 10 to 14 volts at the engine computer. The fuse sits in the junction block. That the block is inside the car is inferred. [The SX4](https://charm.li/Suzuki/2008/SX4%202WD%20L4-2.0L/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1510/) and [the Aerio](https://charm.li/Suzuki/2005/Aerio%20L4-2.3L/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1510/) use the code for the same fault. |
| P1674, P1676, P1685 | Maker playbook | RS416 manual, pages 195 to 201 | The computers on the data line, the order of checks, and that P1674 comes first. |
| P0841, P0965 on the ZC32S with the CVT | Bulletin | [Suzuki, July 1, 2021](https://www.suzuki.co.jp/recall/car/2021/0701/) | The worn control valve body, both codes with their signs, the free repair for ten years at any distance, and the build dates. The page covers Japan. |
| P0171 on the ZC31S | Owner reports | [One owner](https://minkara.carview.co.jp/userid/3466202/car/3305894/6985294/note.aspx), [a workshop's cure](https://www.team-mho.com/swift-airflow/), [its first visit](https://www.team-mho.com/swift-p0171/), [a second owner](https://minkara.carview.co.jp/userid/2287376/car/3738188/8250339/note.aspx), and [a question and answer](https://carview.yahoo.co.jp/ncar/catalog/suzuki/swift_sport/chiebukuro/detail/?qid=10220156015) | The dirty air flow sensor, the failed one, the dented intake pipe, and the seal at the brake booster. The second owner had not cured his car. Nobody in these pages proved the booster seal on their own car. |
| P0420 on the ZC31S | Added to the owner report | [Recall 1717](https://www.mlit.go.jp/jidosha/recall/recall06/08/list/recall08-281_l.pdf) | The converter that comes loose in the pipe, on 8,205 cars built from August 2005 to July 2006. The recall names no code. |
| P0300 to P0304 on the ZC31S | Added to the owner report | [A workshop in Nara](https://ameblo.jp/imae-motors/entry-12680081222.html) | Oil in three of the four plug wells. The manual, page 165, gives the same coil swap test. |

The wiring cost of P1510, 100 to 250, and of the data line codes, 100 to 1,500, are the wiring ranges of the oxygen sensor heater entry in [playbook sources](playbook-sources.md). No page prices these two jobs on a Suzuki.

### Swift Sport guides

The RS416 manual gives every number in the ZC31S guides.

| Id | Source | What the source confirmed |
| --- | --- | --- |
| `swift-sport-zc31s-spark-plugs` | RS416 manual, pages 31, 52, 399, and 400 | The plug, the gap, 25 and 10 newton meters, the order, the change interval, and the 5 seconds with the key on after the battery was off. |
| `swift-sport-zc31s-valve-clearance` | Pages 31, 291 to 296 | The gaps when cold, the turn direction, the special tool, the sealant, and the cover bolts in three passes. |
| `swift-sport-zc31s-drive-belts` | Pages 31, 33, 417, 418, 975, and 976 | Both belts, the push test for a new and a used belt, and the torques. Turning the pulleys by hand is ordinary practice. |
| `swift-sport-zc31s-coolant-change` | Pages 31, 364, 369, and 370 | The flush, the fill, the half and half mix, and 6.2 liters. |
| `swift-sport-zc31s-gearbox-oil` | Pages 31, 817, and 818 | GL-4 75W-90, 2.0 liters, sealant and 21 newton meters on both plugs, and the causes of hard shifting. |
| `swift-sport-zc32s-gearbox-oil` | [An owner in Japan](https://minkara.carview.co.jp/userid/3722838/car/3736310/8619176/note.aspx) | The clips, the plugs, both torques, the gaskets, and the second check on level ground. The 2015 owner's manual gives 75W-80 and 1.8 liters. |
| `swift-sport-zc32s-cvt-trouble` | [Suzuki, July 2021](https://www.suzuki.co.jp/recall/car/2021/0701/), and November 2016 for [the valve body](https://www.suzuki.co.jp/recall/car/2016/1117a/), [the input bearing](https://www.suzuki.co.jp/recall/car/2016/1117b/), and [the pulley](https://www.suzuki.co.jp/recall/car/2016/1117c/) | The three faults, their signs, and the ten years. Fluid type and amount come from the 2015 owner's manual. The engine speed, the prices, and the fluid change that did not last come from [one owner](https://ameblo.jp/a3075085ogt/entry-12821113220.html). |
| `swift-sport-zc33s-spark-plugs` | [An owner's log](https://zc33s.teraren.com/posts/zc33s-spark-plug-upgrade/) | The steps, and 18 newton meters, which he quotes from Suzuki's service manual. The 2017 owner's manual gives the plug and the gap. |
| `swift-sport-zc33s-oil-change` | [The same log](https://zc33s.teraren.com/posts/zc33s-engine-oil-diy-change/) | The panel screws, 35 and 14 newton meters, the filter, and the washer. The 2017 owner's manual gives 5W-30 only, 3.1 and 3.3 liters, the interval, and the minute at idle. |
| `swift-sport-zc33s-gearbox-oil` | [The same log](https://zc33s.teraren.com/posts/mission-oil-change/) | The plugs, the sealant, and 23 and 27 newton meters from the service manual. The amounts come from the owner's manuals: 1.65 liters in 2017, and 1.45 in 2022 and 2025. The second gear reports come from [one owner](https://minkara.carview.co.jp/userid/253850/car/3265723/8010393/note.aspx), [a second](https://minkara.carview.co.jp/userid/3478026/car/3910289/8866985/note.aspx), and [a third](https://zc33scustom.hatenablog.com/entry/2023/05/18/125928). Filling until oil runs out of the hole is inferred from the two older cars. |
| `swift-sport-zc33s-low-boost` | [An owner in Japan](https://minkara.carview.co.jp/userid/3311013/car/3026816/7927485/note.aspx) | The foam strips in the air box, and the boost before and after. Suspecting tuning parts comes from [a tuning shop](https://note.com/vehiclefield/n/n380f23a4b886) and [a question and answer](https://carview.yahoo.co.jp/ncar/catalog/suzuki/swift_sport/chiebukuro/detail/?qid=13276383753). |
| `swift-sport-zc33s-recalls` | [Fuel pump, 5653](https://www.suzuki.co.jp/recall/car/2025/0529/) | The other recalls are [the steering wheel nut](https://www.suzuki.co.jp/recall/car/2025/0206/), also [in Australia](https://www.vehiclerecalls.gov.au/recalls/rec-006262), [the brake booster valve](https://www.vehiclerecalls.gov.au/recalls/rec-005515), and [the cruise control](https://www.suzuki.co.jp/recall/car/2021/0422/). The half full tank comes from [an owner's log](https://zc33s.teraren.com/posts/zc33s-fuel-pump-recall/). |

The three generations overlap in 2017, when Suzuki changed from the 1.6 to the 1.4 turbo. A 2017 Swift Sport gets no guide until its engine size or its chassis code is known. Before, a 2017 turbo car got the guides of the 1.6.

Europe sold the ZC33S as [a 48 volt hybrid with the K14D engine](https://www.pistonheads.com/news/ph-japanesecars/suzuki-swift-sport-goes-hybrid/42059) from 2020. The plug and oil guides tell its owner to follow the car's own manual.

### What a Swift Sport answers over OBD2

The RS416 manual, page 56, says that the ZC31S has the standard plug and answers a generic scan tool over the ISO 9141 K line. The plug is on the underside of the instrument panel on the driver's side. Suzuki built the car in a Euro-OBD version and another one, and a generic tool reads only the starred codes of the Euro car. P1501, P1502, P1603, P1678, and P0350 have no star, so they have no entry. No page shows a plain ELM327 on a Japanese ZC31S. The Japanese pages above read P0171 with workshop tools or do not name the tool.

### Suzuki leads that were dropped

- ZC32S timing chain noise, because no page showed a cause and a cure on this engine.
- ZC33S boost codes P0234 and P0299, and its purge valve, because every page found was a content farm or covered another car.
- ZC33S coolant change. The amounts are known, 5.4 liters for the manual and 5.6 for the automatic, but the only full account has the drain plug shoot out and gives no torque.
- The ZC31S thermostat, because the intake manifold and the alternator come off first.
- ZC32S clutch fluid leak at the release cylinder, from one car at one dealer.
- Radiator, alternator, and air conditioning failures on the ZC31S and ZC32S, from one parts seller who gives no signs or cars.
- The Japanese mirror, radiator fan, and front spring warranty extensions. The fan and the spring lists leave the ZC33S out, and a folding mirror is a small fault.
- Australian recall REC-001251 for loose CVT drive plate bolts, because the page gives no years.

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
| `swift-sport-zc32s-spark-plugs` | Swift Sport 2012-2017 | [iFixit](https://www.ifixit.com/Guide/2010+2011+2012+2013+2014+2015+2016+2017+Suzuki+Swift+Spark+Plugs+Replacement/150670) | The steps, the 1.0 to 1.1 millimeter gap, and 25 newton meters. The plug, NGK SILFR6A11, comes from [the 2015 owner's manual](https://www.suzuki.co.jp/car/owners_manual/data/pdf/Web99011-71L32-000.pdf). |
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

## Left out

- Honda P1758, P1786, P16F7, and P154A, because no title was read.
- NHTSA 10015291, which links P1009 and P2649 to the VTEC oil pressure switch. Honda's own tip names only P2646 and P2647, and its charts for the other two never check the switch.
- Honda P0325, because four owner threads ended with no confirmed cause.
- Honda bulletins 08-002, 12-052, 09-047, 06-051, 08-087, and 02-028. Each has a source, but the faults are rare or on cars outside this list.
- Spark plugs on the K20 Civic Si, and D-series valve gaps. Both have a source. The D-series gaps are 0.18 to 0.22 millimeters for the intake and 0.23 to 0.27 for the exhaust.
- Mazda 10085422 and 10091809. NHTSA lists the MX-5, but the documents cover the Mazda3, CX-5, and Mazda6.
- Mazda 10020206 for P0012 on the 2001 and 2002 Miata, because its summary gives no cause and no fix.
- Mazda P1200 on the 2016 and later MX-5, because one owner's story is not a pattern.
- Suzuki P1622, because two manuals disagree.
