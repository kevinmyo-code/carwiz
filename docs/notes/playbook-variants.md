# Make and model playbook variants

A playbook variant tells Otto what a carmaker's own bulletin says about one code on one car. When the user asks about a code, `code_playbook` adds every variant that fits the car on the call, before the general causes, with its source. It does so for a code with no playbook too, such as P2096, and then Otto fills the gaps from general knowledge. A variant can name any code that has a meaning in Otto's code tables, a maker code included. The table is `BULLETIN_VARIANTS` in `shared/garage/.../playbook/BulletinVariants.kt`. Written 2026-12-17.

Variants come from two kinds of source. A maker's bulletin is a fact about the car. An owner report is what owners and mechanics commonly find, and Otto says so, never states it as fact, and has the user run the test before buying parts. Bulletins are in `BulletinVariants.kt`, owner reports in `OwnerReportedVariants.kt`, and Otto gives bulletins first. The Honda, Mazda, and Suzuki entries added on 2026-12-21 sit in their own files, and [their sources](honda-mazda-suzuki-sources.md) say what each tester car got. BMW has its own files too, which `BmwVariants.kt` joins. `ChryslerVariants.kt` holds [the recalls and bulletins for Chrysler, Dodge, and Plymouth cars and the Jeep Grand Cherokee](#chrysler-recalls-and-bulletins).

## Rules for a bulletin variant

- Write a variant only from a maker's own bulletin or recall notice. Cite its NHTSA id, or the maker's number when the notice itself was read, or both.
- Read the full text when it exists. NHTSA has a PDF for most bulletins since about 2009, and copies of the factory manuals at charm.li hold many older ones. The NHTSA summary alone is enough only when it states the cause or the fix, and the variant then says no more than the summary. A summary can leave out which engines, build dates, or transmissions a bulletin covers.
- Write the finding in our own words. Do not paste the summary. [Whether Otto may quote bulletin text is an open question](../recommendations/vehicle-knowledge-sources.md#nhtsa-recalls-complaints-communications-and-investigations).
- Match on make, model, and model years. Add the engine size or the fuel type when the bulletin names them. A detail that the match names must be known on the car, or the variant stays silent. A build date limit goes in the words, because the app does not know the build date.
- Skip a bulletin that names a code but gives no cause and no fix, such as a "dealer message" asking for parts to inspect.
- When a vPIC model name also covers a trim with another engine, leave that trim out with `exceptTrims`. vPIC calls the BMW X3 M an X3, and the M has a different six.
- Read the maker's own code list for that car and year before you tie a P1 code to it. [Some codes have two meanings](maker-codes.md#codes-with-two-meanings), which depend on the engine or the year.
- Look for a recall or a longer warranty on the part, because the repair may be free. Name a recall only in an entry about the part that it replaces, since Otto's recall lookup finds the others. NHTSA does not list emissions recalls, so the lookup misses those and an entry must name them.

## Rules for an owner report

Kevin asked on 2026-12-17 for common issues from what Claude knows plus forums, each with a test and a fix.

- Name a cause only if owners or mechanics report it as a pattern for that car or engine, not a single story and not advice that fits any car.
- Link at least one public page that was opened and read and that names the cause for that car, and that agrees with what Claude knows. Kevin chose this bar on 2026-12-17, over two independent pages. Content farms that write "P0171 causes" pages for every car do not count.
- Write the issue, the test, and the fix in our own words. Never paste forum text. [The sources note](../recommendations/vehicle-knowledge-sources.md#reddit-and-forums) says forum posts belong to their writers.
- Give a test the user can do in the driveway or with Otto's live data, and the usual fix.

## How to find candidates

`python tools/playbooks/find_bulletins.py --make FORD --model F-150 --codes P0420,P0430` lists every communication that names the codes. Then `python tools/playbooks/read_bulletin.py 10170691` prints a communication's maker number, date, cars, and the text of its PDF. It takes the PDF's address from NHTSA's own API. Most communications from before about 2009 have no PDF, so only the summary can be read.

## What the tester cars got

| Car | Variants | Notes |
| --- | --- | --- |
| Ford F-150, 3.5 EcoBoost | P0420 and P0430, 2021 only | No bulletin names P0171 to P0175 for the 3.5 EcoBoost. The 2022-2023 PowerBoost hybrid has emission recall 24E04. The 2.7, 3.3, and 5.0 engines have more. |
| Mitsubishi Outlander | P0171 and P0139 for 2014-2016 2.4L, P0420 for 2008-2010 2.4L | Both are false codes fixed by software. |
| Mitsubishi Lancer Evolution X | None | The 2009-2010 P0420 bulletin covers the 2.4L Lancer, not the Evolution. |
| Honda K-series | P0171 on the 2003 Accord ([03-043](https://charm.li/Honda/2003/Accord%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Recalls/Generals/Campaign%20-%20Engine%20Intake%20Air%20Breather%20Pipe%20Replacement/)) and 2007-2009 CR-V ([08-067](https://charm.li/Honda/2007/CR-V%202WD%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Controls%20-%20MIL%20ON%2FDTC%20P0134%2FP0135%2FP0171%2FP1157/)), P0420 on the 2003 Accord ([03-063](https://charm.li/Honda/2003/Accord%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Controls%20-%20MIL%20ON%2FDTC%20P0420%20Is%20Stored/)) and Element ([03-031](https://charm.li/Honda/2003/Element%202WD%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Controls%20-%20MIL%20ON%2FDTC%20P0420%20Is%20Stored/)) | The advice to keep the converter until the software is updated is from [Honda Service News, July 2004](https://charm.li/Honda/2003/Accord%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins/Engine%20Controls%20-%20DTC%20P0420%20Service%20Manual%20Revision/). The Civic Si, RSX, and TSX bulletins are in [the Honda sources](honda-mazda-suzuki-sources.md). The FD2 Civic Type R was not sold in the US. |
| Mazda MX-5 | P0171 for 2016-2023, P0172 for 2016-2018 | The NB and NC have EVAP bulletins only. |
| Jeep Cherokee XJ | P0420 for the 1996 4.0L and 1997-1998 2.5L, from [emissions recall E22](https://charm.li/Jeep/1996/Cherokee%204WD%20L6-242%204.0L%20VIN%20S%20MFI/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Recalls/Emissions/Recall%20-%20PCM%20Reflash%2FInspect%2FReplace%20Catalytic%20Converter/Overview/) | It replaced an entry that knew only of an ended converter warranty, NHTSA 10018993. E22 is an EPA recall, so NHTSA's recall lookup does not list it. |
| BMW N52 sixes | P0300 to P0306 from SI B12 18 14. P0011 to P0017, P0340, and P0341 from SI B12 14 12. | The generic codes are mapped from BMW's own fault codes. See [BMW bulletins](#bmw-bulletins). |
| BMW E36 and E46 | 23 bulletins since 2026-12-22 | See [the E36 and E46 note](bmw-e36-e46.md#bulletins). |
| BMW B46, B48, B58 | 22 findings from 29 bulletins since 2026-12-22 | See [the B46, B48, and B58 note](bmw-b48-b58.md#findings-from-bmw-bulletins). |
| Other Chrysler, Dodge, Jeep, and Plymouth cars | 5 recalls and 4 bulletins since 2026-12-22 | See [the table below](#chrysler-recalls-and-bulletins). |
| Suzuki Swift Sport ZC32S | P0841, P0965 | From Suzuki Japan, in [the Suzuki section](honda-mazda-suzuki-sources.md#suzuki). The car was not sold in the US, so NHTSA has nothing. |

Three of these cars got many more entries on 2026-12-21, in files of their own. See [Mitsubishi](mitsubishi-coverage.md), [Jeep Cherokee XJ](jeep-xj-coverage.md), and [Nissan S13 and 240SX](nissan-s13-coverage.md).

## Owner reports so far

A search on 2026-12-17 checked the tester cars for P0171 to P0175, P0420, and P0430. Four patterns met the rules above. A second pass for the misfire and P0128 playbooks added three more. A pass for the BMW N52 on 2026-12-20 added four more. A pass on 2026-12-21 for the BMW [E36 and E46](bmw-e36-e46.md#owner-reports) and the [B46, B48, and B58](bmw-b48-b58.md#owner-reports) added the reports that those notes list. The [2026-12-21 fact-check](fact-check-2026-12-21.md) corrected six of the first eleven, and its second pass replaced [the sources of three N52 reports](#sources-of-the-n52-reports).

| Car | Codes | Pattern |
| --- | --- | --- |
| BMW E46 3 Series sixes, 1999-2006 | P0171, P0174 | Vacuum leaks: intake boot, CCV hoses, DISA O-ring, oil cap seal |
| Jeep Cherokee XJ 4.0, 1996-2001 | P0171, P0174 | Injector O-rings, CCV hose, throttle body bellows. No MAF sensor |
| Ford F-150 3.5 EcoBoost, 2011-2020, and Explorer 3.5 EcoBoost, 2013-2019 | P0171, P0174 | Fuel rail pressure sensor reads wrong, seen on two Explorers |
| BMW E46 3 Series sixes, 1999-2006 | P0128 | Thermostat stuck open |
| Ford F-150 3.5 EcoBoost, 2011-2020 | P0300 to P0306 | Worn or cracked spark plugs; owners change them near 50,000 miles |
| Mitsubishi Lancer Evolution X | P0300 to P0304 | Stock plugs fail when overtightened |
| Ford F-150 3.5 EcoBoost, 2011-2020 | P0420, P0430 | Aftermarket converters often fail the monitor; one 2016 truck cleared only with Ford converters |
| BMW N52 sixes | P0171, P0174 | The crankcase vent diaphragm in the plastic valve cover tears; an early metal cover has a separate valve |
| BMW N52 sixes | P0128 | The electric thermostat sticks open; owners often change the water pump with it, since the pump often fails between about 75,000 and 120,000 miles |
| BMW N52 sixes | P0011, P0012, P0014, P0015 | A dirty or worn VANOS solenoid; swap the intake and exhaust solenoids to see if the code moves. If it stays, a shop looks at the VANOS sprockets and the camshaft bearing |
| BMW N52 sixes | P0300 to P0306 | A leaking valve cover gasket fills the spark plug wells with oil |

The 2015 and 2016 F-150 also came with a 3.5 V6 without turbos. vPIC names the turbos from 2017 on, and says nothing about them for 2011 to 2016. On the 2015 and 2016 trucks the eighth character of the VIN tells the engines apart: G is the EcoBoost and 8 is the engine without turbos, in Ford's own [2015](https://www.blueovaltrucks.com/tech/pdf_documents/2015-Ford-VIN-Guide.pdf) and [2016](https://www.blueovaltrucks.com/tech/pdf_documents/2016-Ford-VIN-Guide.pdf) VIN guides. Since Kevin's pick on 2026-12-21, `TurbosFromVin.kt` reads that letter, also on trucks that were saved earlier. A truck with no VIN counts as an EcoBoost when the user names the engine so. Without either, Otto gives it no EcoBoost report. `ECOBOOST_35_F150` in `FordCars.kt` holds the match.

### Sources of the N52 reports

Three of these reports used to cite a BMW Tuning page, which is a general list and describes no repair. The VANOS report also cited a thread about the turbo N54. They cite these pages since 2026-12-22:

- **Water pump.** [Owners who say when their N52 pump failed](https://g42.bimmerpost.com/forums/showthread.php?p=18475386). The answers run from 76,000 to 120,000 miles, and many owners changed the thermostat with it.
- **VANOS solenoid.** [BimmerWorld](https://www.bimmerworld.com/Engine/Engine-Maintenance/VANOS-Camshaft-Solenoid-N51-N52-N54-E82-E90-E92-E60-F10-E83-E70-E85-E89.html) calls it a common failure and sells one part for both cams. [An N52 330xi thread](https://g42.bimmerpost.com/forums/showthread.php?p=14956745) gives the swap test and the cleaning.
- **VANOS sprockets.** On [a 2007 328xi with BMW fault 2A87](https://g42.bimmerpost.com/forums/showthread.php?p=31602335), new sprockets and a new camshaft bearing strip were the repair. New solenoids had not helped another owner in that thread.
- **Oil in the plug wells.** [BavMods](https://bavmods.com/pages/how-to-replace-spark-plugs-on-bmw-n52-engine-e9x-e8x-e6x-and-more-e-chassis-diy-guide) ties it to the valve cover gasket. For [the owner of a 2010 328i](https://g42.bimmerpost.com/forums/showthread.php?p=22245892) a new gasket leaked again, so the cover itself may be warped.

### Cars with no pattern

No pattern was found for the Outlander, the K-series Hondas, the Evo X, the Swift Sport, or the MX-5 on these codes. Forum knowledge for those cars is mostly about misfires, boost leaks, and EVAP, which come with those playbooks.

## Bulletins for misfire, EVAP, and P0128

The misfire, EVAP, and P0128 playbooks landed on 2026-12-17, and these bulletins were read and added: Ford TSB 13-8-1 (2011-2012 3.5 EcoBoost charge air cooler misfire, read on Ford's own service page; no NHTSA id was found for it), Ford TSBs 19-2286 and 19-2384, Mitsubishi 10024797 and TSB-13-13-001REV, Ford SSM 48991 (10177705) and TSB 21-2168 (10198582), Mazda 01-002/18 (10129576), Acura 10118837, and Chrysler [18-35-98](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/PCM%20-%20False%20Mil%20ON%2C%20DTC%20P0443%20Set/) (603111). Mazda 10032546, about the fuel caps of the 2006 and 2007 cars, is folded into the entry for 01-002/18, which covers the same cars and codes.

Left out, because the summary gives no cause and no fix: Ford 10058096 (2011-2013 EcoBoost misfires), Acura 630973 (2002 RSX P0128), and Chrysler 609988 (1997-2000 Cherokee leak detection pump).

## Chrysler recalls and bulletins

The [second pass of the fact-check](fact-check-2026-12-21.md#entries-that-landed-the-same-day) added these on 2026-12-22. The Chrysler playbooks told owners to test and buy parts that a recall or a software update covers. Each car sets the code in the code index of its factory manual, except the 1998 Durango, where P1682 is inferred from the 1998 Dakota.

| Cars | Codes | Source | Finding |
| --- | --- | --- | --- |
| Jeep Grand Cherokee, 2000 and 2002 | P1491 | Safety recall F25, [NHTSA 06V-199](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=06V199000) | The plastic blades of the electric fan can break off and hit someone who has the hood open. Dealers fit a new fan. |
| Jeep Grand Cherokee 4.0, 2004 | P0320, P1391 | Safety recall D13, [NHTSA 04V-112](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=04V112000) | The insulation on the crankshaft sensor's wires cracks, water gets in, and the engine can stall. Dealers replace the sensor. |
| Chrysler Sebring and Dodge Stratus, 2001 | P0320, P0335, P1391 | [NHTSA 00V-299](https://api.nhtsa.gov/safetyIssues/byNhtsaId?filter=recalls&nhtsaId=00V299002) | The crankshaft sensor's wires rub on a heat shield until they short, and the engine can die. Dealers move the wires. It covers 554 cars built from April 20 to July 24, 2000. Those are most likely the coupes, because [the first sedans](https://www2020.theautochannel.com/news/press/date/20000717/press020672.html) left the line on July 18, 2000, and [the same recall](https://api.nhtsa.gov/safetyIssues/byNhtsaId?filter=recalls&nhtsaId=00V299001) covers the Mitsubishi Eclipse and Galant. [The coupe's code list](https://charm.li/Chrysler/2001/Sebring%20Coupe%20V6-3.0L%20VIN%20H/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/) has P0335. |
| Dodge Durango, 1998 | P1682 | [NHTSA 98V-019](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=98V019000) | The alternator's cable is loose at the power distribution center, which can start a fire. Dealers tighten it. |
| Dodge Ram, 2001 | P1682 | Safety recall B04, [NHTSA 02V-042](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=02V042000) | The alternator's wire works loose at the power distribution center, which can start a fire. Dealers check and tighten it. |
| Minivans, 1998, 2.4, 3.3, and 3.8 | P1491 | [Notification 771](https://charm.li/Chrysler/1998/Town%20%26%20Country%20Van%202WD%20V6-201%203.3L%20VIN%20R%20SMFI/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Recalls/Generals/Campaign%20-%20Radiator%20Fan%20Relay%20and%20PCM/Owner%20Letter/), May 1998 | The radiator fan relay may not turn the fans on. The repair was a new relay and new software. |
| Minivans, 2001-2003, 3.3 and 3.8 | P1594 | [18-023-03](https://charm.li/Chrysler/2001/Town%20%26%20Country%20LWB%20AWD%20V6-3.8L%20VIN%20L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Controls%20-%20Battery%20Lamp%20ON%2FFalse%20DTC%20P1594/), June 2003 | The code and the battery light can be false. New software fixes that. |
| Chrysler PT Cruiser automatic, 2001, built before April 26, 2000 | P0645, P1282, P1489, P1490, P1495 | [18-07-00](https://charm.li/Chrysler/2001/PT%20Cruiser%20L4-2.4L%20VIN%20B/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/MIL%20ON%20-%20DTCs%20P0645%2C%20P1282%2C%20P1489%2C%20P1490%2C%20P1495%20Set/), June 2000 | Turning the key off in gear with a foot on the brake sets false codes. The repair is a diode at the transmission computer. |
| Dodge Viper and Ram SRT-10, 2004 | P0320, P1494 | [18-004-05](https://charm.li/Dodge%20and%20Ram/2004/RAM%20SRT-10%20Pickup%20V10-505%208.3L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Controls%20-%20MIL%20ON%2FErroneous%20DTC%27s%20P0320%2FP1494/), January 2005 | The codes can be false. New software fixes that. |

Four more recalls name an alternator cable or harness that can start a fire: [95V-193](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=95V193000) on the 1996 Cherokee and Grand Cherokee, [95V-237](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=95V237000) on the 1996 Ram, [04V-337](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=04V337000) on the 2004 Liberty, and [04V-385](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=04V385000) on the 2004 Ram. None is an entry, because the pass did not confirm that those cars set P1682. Otto's recall lookup finds them.

## BMW bulletins

BMW bulletins name BMW's own fault codes, such as 2D5A, not generic P codes. The generic codes on a BMW bulletin variant are inferred from what the BMW codes mean. No BMW bulletin states them. A variant keeps the BMW codes in its words when a shop would ask for them.

`N52_CARS` in `shared/garage/.../playbook/BmwCars.kt` lists the US N52 sixes by the model names that vPIC decodes from a VIN. vPIC gives those cars a 3.0 liter size and no engine code. The list leaves out two groups, because the same model name and size also covers a turbo N54 or N55, and `CarMatch` cannot tell them apart:

- The 2009 and later Z4.
- The 2011 and later X3.

The 2012 and 2013 328i matches only with a 3.0 liter engine, because the 2012 F30 328i has the 2.0 liter N20. The X5 matches only on gasoline, because the xDrive35d has a 3.0 liter diesel.

| Bulletin | NHTSA id | Codes | Finding |
| --- | --- | --- | --- |
| SI B12 18 14, September 2015 | 10147237 | P0300 to P0306 | Bosch ignition coils on N51 and N52 engines built from April 2006 wear out and misfire. BMW fits Delphi coils, part 12 13 8 616 153. |
| SI B11 02 08, 2020 | 10181214 | P0011, P0012, P0014, P0015 | Too little oil pressure reaches the intake VANOS unit on N51, N52, and N54 cars built from March 2005 to January 2010. BMW checks the insert in the oil filter cap, then replaces both VANOS solenoids. |
| SI B12 14 12, October 2014 | 10149287 | P0011, P0012, P0014 to P0017, P0340, P0341 | VANOS gear bolts loosen or break on N51, N52, and N55 cars built from September 2009. NHTSA recalls 14V-176 and 23V-707 now cover them, free, up to July 2012. The bulletin names BMW faults 2D5A, 2D5B, 2D60, 2D61, 2D9F, and 2DA1. |

The car list of the VANOS variant follows the two recalls, not the bulletin, so it adds the 640i, the X6, and the Z4. It comes from NHTSA's recall data and [BMW's own recall sheet](https://static.nhtsa.gov/odi/rcl/2023/RCRIT-23V707-7601.pdf). The app does not know the build date, so the variant sends the user to nhtsa.gov/recalls or a dealer with their VIN before they pay for anything.

BMW SI B11 03 08 (NHTSA 10145282) lists the N52 and says that faults in the crankcase vent system raise the mixture adaptations. It names no cars, so it is not a variant. It backs the N52 owner report for P0171 and P0174.
