# Fact-check of Otto's car knowledge, 2026-12-21

Kevin asked for a check that tries to prove Otto's playbooks, test thresholds, and repair guides wrong. This note lists what the check covered, what it changed, the source for each change, and what is still open.

For each claim that Otto speaks, the check looked for a page that contradicts it. A maker's own manual, bulletin, or recall beat every other page. A clear contradiction was fixed. Mixed evidence, and any change that would alter a test's verdict or a reminder, went to Kevin. [He picked five changes](#kevins-picks), and [one item](#left-for-kevin) stays open.

## What was checked

| What | Claims | Held up | Fixed | Open |
| --- | --- | --- | --- | --- |
| Bulletins | 28 | 21 | 7 | 0 |
| Repair guides, leak spots, and owner reports | 99 | 33 | 61 | 5 |
| BMW engine codes and their bulletins | 19 | 15 | 4, in PR 589 | 0 |

NHTSA has no full copy of 8 of the 28 bulletins. Five of them were read in full later, in copies of the makers' manuals at charm.li. For the other three, the check read NHTSA's summary.

The check also read every playbook, live test, and service interval, and changed the text of 13. It compared the 2,674 maker code titles between makers by script, compared Ford's with Ford's own list, and looked up about 250 by hand. On 2026-12-22 it read the 913 titles of Volkswagen and Audi, Subaru, Kia, Jaguar, Mercedes, and Geo against manuals on charm.li. It then compared the 1,227 titles of nine other makes with the makers' own code lists there. Last, it read a few repair pages for each code, out of about 3,400 models from 1996 to 2013, to find codes that mean something else on newer cars. A last pass compared these titles, and the 749 that this project had already checked, with the saved pages word by word. It also covered cars that one maker built for another, such as the Volkswagen Routan. [Maker code meanings](#maker-code-meanings) has the result.

Three more parts were checked last: [the standard code titles](#standard-code-titles), [the freeze frame's normal ranges](#freeze-frame-ranges), and [the port locations](#obd-port-locations).

## Safety advice

| Otto said | Otto says now | Source |
| --- | --- | --- |
| With a flashing check engine light, "drive gently and get it fixed soon". | Ease off. If it keeps flashing, stop away from dry grass and turn the engine off for 10 minutes. If it flashes again, have the car towed. | [Honda's 2013 Accord manual](https://www.manualsdir.com/manuals/240848/honda-2013-accord-sedan.html?page=562), [Ford's 2003 Town Car guide](https://www.fordservicecontent.com/Ford_Content/catalog/owner_guides/03towog1e.pdf) |
| To find a vacuum leak, spray carb or brake cleaner at a running engine. | Mist water on a cold engine, clear of the belt, or have a shop run a smoke test. | [The leak spot sources](vacuum-leak-spots.md) |
| Nothing about exhaust fumes, although tests and guides run a parked engine. | Run a parked engine only outdoors, never in a garage, even with the door open. | [CDC](https://www.cdc.gov/carbon-monoxide/about/index.html), which says so of a garage attached to a house |
| Brake switch codes P0719 and P0724: nothing about driving without brake lights. | If the brake lights never come on, do not drive. If they never go off, the car may shift out of Park without the pedal, so set the parking brake. | Recalls [Subaru 19V-149](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=19V149000), [Nissan 19V-235](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=19V235000), and [Hyundai 15V-759](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=15V759000) |
| Cam timing codes with a rattle: "have it checked soon". | Stop and have the car towed. A chain or belt that jumps can let the valves hit the pistons. | [MechanicBase](https://mechanicbase.com/trouble-code/p0017/), [YourMechanic](https://www.yourmechanic.com/article/p0016-obd-ii-trouble-code-camshaft-position-a-camshaft-position-correlation-bank-1-by-jay-safford) |
| Clean the throttle body with throttle body cleaner. | Wipe it with a dampened cloth, with the engine and ignition off. Never spray an electronic throttle or push its plate with the key on. | [MOTOR, November 2016](https://www.motor.com/wp-content/uploads/4_ForeignService_1116.pdf), [Vehicle Service Pros](https://www.vehicleservicepros.com/tsbs/article/53093232/dirty-little-secret-2016-06-27) |
| Guide pages on the screen said nothing about exhaust fumes, and one B58 guide said to open the garage door and start the engine. | Every guide that runs the engine carries the warning, on calls and on its page. | The CDC page above |
| Boost leak test: no limits. | Engine off, oil cap off, air in slowly, never past the tester's limit. | [The leak spot sources](vacuum-leak-spots.md) |

## Repair guides

All 15 guides changed. [The guide notes](repair-guides.md#facts-from-other-pages) list each fact and its page. These mistakes could have hurt someone, damaged the car, or wasted money:

- The Pentastar guide disconnected the battery first, which makes the fuel pressure release impossible. It also said only "Mopar-spec coolant", but Chrysler changed the coolant for 2013 and warns against mixing the two.
- The K24 cam actuator guide left out the step that turns the actuator back to its locked position. It also named the part that Honda has since replaced.
- The K24 valve guide called ticking a sign of tight valves. Ticking means loose valves. Tight valves are quiet and can burn.
- The N52 belt and water pump guides left out the final 90 degree turn of the bolts.
- The N52 valve cover guide listed aluminum bolts for every car. They fit only the early metal cover.
- The N52 oil filter housing guide allowed an abrasive pad. GM says that the grit has damaged engines.
- The XJ guides missed the special crank sensor bolts, and the bleed hole that must sit at the top of the thermostat.
- The EcoBoost plug guide also showed on 2015 and 2016 trucks that have the 3.5 V6 without turbos. It now shows only when the VIN or the owner names the EcoBoost.
- The same guide said to let the engine cool and to move the PCV valve aside. [Ford's manual](https://charm.li/Ford/2012/F%20150%202WD%20V6-3.5L%20Turbo/Repair%20and%20Diagnosis/Powertrain%20Management/Ignition%20System/Spark%20Plug/Service%20and%20Repair/Spark%20Plugs/) says to take the plugs out of a warm engine, not a hot or a cold one, and never to adjust the gap. Taking the PCV valve out breaks it.

## Bulletins and owner reports

| Entry | What was wrong | Source |
| --- | --- | --- |
| BMW VANOS bolts | It never said that recalls 14V-176 and 23V-707 replace the bolts free, or that the engine can stall. The car list was too short. | [BMW's recall sheet](https://static.nhtsa.gov/odi/rcl/2023/RCRIT-23V707-7601.pdf) |
| MX-5 P0172, 2016-2018 | It left out Mazda's advice to change the oil right away. | [NHTSA 10142533](https://static.nhtsa.gov/odi/tsbs/2018/MC-10142533-9999.pdf) |
| F-150 2.7 P0128, 2018-2020 | It named two sensors. Ford fits a new heater hose with the sensor in a new spot. | [TSB 21-2168](https://static.nhtsa.gov/odi/tsbs/2021/MC-10198582-0001.pdf) |
| F-150 2.7 fuel trim, 2018 | It left out who gets new injectors: only trucks built before July 12, 2018 that fail a pressure test. | [TSB 20-2324](https://static.nhtsa.gov/odi/tsbs/2020/MC-10180534-0001.pdf) |
| F-150 5.0 flex fuel, 2018-2020 | It ruled out a failed part. Ford's newer message does not. | [SSM 49050](https://static.nhtsa.gov/odi/tsbs/2020/MC-10179316-0001.pdf) |
| F-150 2.7 P0420, 2018-2020 | It blamed high sulfur fuel, which only an older bulletin does. | [TSB 24-2184](https://static.nhtsa.gov/odi/tsbs/2024/MC-11001582-0001.pdf) |
| Honda CR-V P0171, 2007-2009 | It left out the 2009 car, three codes, and the fix. | [Honda 08-067](https://charm.li/Honda/2007/CR-V%202WD%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Controls%20-%20MIL%20ON%2FDTC%20P0134%2FP0135%2FP0171%2FP1157/) |
| Honda Accord and Element P0420, 2003 | It covered every version. Honda's update is for the four-cylinder Accord and the Element with a manual transmission. | [Honda 03-063](https://charm.li/Honda/2003/Accord%20L4-2.4L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20Controls%20-%20MIL%20ON%2FDTC%20P0420%20Is%20Stored/) |
| Jeep Cherokee P0420, 1996-1998 | It knew only of a warranty that has ended. An emissions recall replaces a converter that rattles for free. | [Recall E22](https://charm.li/Jeep/1996/Cherokee%204WD%20L6-242%204.0L%20VIN%20S%20MFI/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Recalls/Emissions/Recall%20-%20PCM%20Reflash%2FInspect%2FReplace%20Catalytic%20Converter/Overview/) |
| Jeep Cherokee P0443, 1999 | It left out the build date and the software fix. | [Chrysler 18-35-98](https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/PCM%20-%20False%20Mil%20ON%2C%20DTC%20P0443%20Set/) |
| BMW B58 crankcase vent valve | It told the owner to buy a kit. BMW covers the valve for 15 years or 150,000 miles on many of these cars. | [SI B01 14 23](https://static.nhtsa.gov/odi/tsbs/2023/MC-10245365-0001.pdf) |
| MX-5 P0455, 2006-2007 | One entry said to check the cap, and another said not to touch it. They are one entry now. | [Mazda 01-002/18](https://static.nhtsa.gov/odi/tsbs/2018/MC-10129576-9999.pdf) |

Six of the eleven owner reports changed. Three of them also reached F-150s without turbos. The converter report claimed more than its two source trucks show. [The variant notes](playbook-variants.md#owner-reports-so-far) list all eleven.

## Playbook wording

- **Thermostat.** Otto called 90 to 105 °C normal for every car. Honda thermostats open at 76 to 80 °C, and BMW aims for up to 112 °C on the N52. The advice, the live test, and the freeze frame's coolant band now follow the make's own thermostat. [The playbook sources](playbook-sources.md) hold the numbers.
- **Chrysler P1281.** The code does not always take 20 minutes. The time depends on the load and the starting temperature, and extreme cold alone can set it.
- **Throttle sensor.** A broken signal wire reads low on a Toyota and high on a Jeep, so the advice names both.
- **One lean bank.** An exhaust leak ahead of the front oxygen sensor can also cause it. See [Vehicle Service Pros](https://www.vehicleservicepros.com/industry-news/article/53089989/troubleshooting-exhaust-emissions-2019-12-13).
- **Catalytic converter.** Otto now mentions the federal warranty of 8 years or 80,000 miles. See [EPA](https://www.epa.gov/node/158777).

## Maker code meanings

The public list had copied one maker's codes into another maker's file. The list now drops 123 such rows, and 321 titles come from the makers' own documents. More than half of those codes mean one thing on some models and another on others, often because the maker reused an old code on newer cars. Their titles name both. Six of these codes have a playbook that gave the wrong repair on a car from another maker: P1167, P1381, P1508, and P1509 on the Honda Passport or the Acura SLX, P1633 on the Mazda 626, Tribute, and B-Series, and P1603 on the Mitsubishi Raider. Those playbooks now name the cars and [what to check there](honda-mazda-suzuki-sources.md#facts-from-other-pages), and a test fails when a playbook leaves such a car out.

- **Nissan and Infiniti.** 100 codes were Honda's or Mazda's, so an Infiniti owner heard about Honda's VTEC. Six more titles lost their Honda half. Three titles changed later. From 2005 on, [P1550](https://charm.li/Nissan-Datsun/2007/Frontier%204WD%20V6-4.0L%20%28VQ40DE%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1550/) is the battery current sensor.
- **Jeep, Dodge, Chrysler, and Ram.** 21 codes were GM's. Chrysler's own bulletins contradict two of them. Five more titles changed. [P1194](https://charm.li/Chrysler/2002/300M%20Special%20V6-3.5L%20VIN%20G/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/Diagnostic%20Trouble%20Code%20Descriptions/Powertrain%20Control%20Module%20%28PCM%29/) is an oxygen sensor heater, which the public list left out. P1291 is the intake air heater of a Ram diesel, not a fuel heater.
- **Ford.** 20 titles were wrong against [Ford's list](https://cdn.shopify.com/s/files/1/0067/5813/7919/files/Ford_Master_DTC_List.pdf). P1442 is a fuel vapor leak, P1383 is retarded and not advanced, and P1461 and P1462 were swapped. The other 386 codes that both lists hold show no contradiction. On a Mercury Villager, P1217 is an overheating engine.
- **GM.** 98 titles changed, and most have a second meaning. P1682, a common no-start code, now has GM's title. P1260 had Ford's anti-theft title. P1684 said only Driver 5 Line 4, and is [the temperature sensor inside the computer of the 6-speed transmission](https://charm.li/Chevrolet/2006/Corvette%20V8-6.0L%20VIN%20U/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1684/).
- **BMW.** 29 titles changed. On a 1996 to 2000 car with the M52 engine, six more codes mean something else. [P1750](https://charm.li/BMW/1998/328i%20%28E36%29%20L6-2793cc%202.8L%20DOHC%20%28M52%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/Diagnostic%20Trouble%20Code%20Descriptions/P%20Codes/P1743/) is a low battery voltage there, not a transmission solenoid. P1761 is the shift lock solenoid. P1540 and P1541 are [the Sport button](https://charm.li/BMW/2007/328i%20Sedan%20%28E90%29%20L6-3.0L%20%28N52K%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1540/) from 2007 on, and the pedal sensor before that.
- **Mazda.** 31 titles changed. Eight of them are for the rotary oil pump of the RX-8. [P1506](https://charm.li/Mazda/2000/626%20ES%20L4-2.0L%20DOHC/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1506/) and P1507 trade places on a 2000 or newer 626.
- **Toyota.** 11 titles changed. Three of them are for the [turbo valves of the Supra](https://charm.li/Toyota/1997/Supra%20Liftback%20L6-2997cc%203.0L%20DOHC%20MFI%20Twin-Turbo/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1652/). Three others named bank 1 for a bank 2 code. On a 2004 to 2009 Prius, [P1121](https://charm.li/Toyota/2007/Prius%20L4-1.5L%20%281NZ-FXE%29%20Hybrid/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1121/) is a stuck coolant valve, not the accelerator pedal. The hybrid codes P3000 and P3100 were filed under Volkswagen.
- **Honda and Acura.** 22 titles changed. 17 of them mean something else on [the Passport](https://charm.li/Honda/2001/Passport%20EX%202WD%20V6-3165cc%203.2L%20DOHC%20MFI/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1106/) and the Acura SLX, which Isuzu built. On a 2002 or 2003 CR-V, Civic Si, or RSX, [P1361](https://charm.li/Honda/2002/CR-V%20EX%204WD%20L4-2.4L/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1361/) and P1362 are cam sensor B, not A.
- **Volkswagen and Audi.** 26 titles changed. 17 of them have a second meaning on [the Routan](https://charm.li/Volkswagen/2010/Routan%20%287B1%29%20V6-3.8L%20%28CGUA%29/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1572/), a minivan that Chrysler built. P1165 said lean and means rich. P1177 is about bank 2, not bank 1.
- **Subaru.** Nine titles changed. P1301 said fire, and is a misfire.
- **Kia.** 19 titles changed, and 15 of them have a second meaning. On an Optima V6 or a Sedona, P1624 is the cooling fan relay.
- **Jaguar.** 29 titles changed, and 19 of them have a second meaning. On an S-Type, P1235 and P1237 are the fuel pump, not the cruise control.
- **Mercedes.** Five titles gained a second meaning.
- **Suzuki and Mitsubishi.** 11 titles changed. Seven of them have a second meaning on a car that another maker built: the Suzuki Equator from Nissan, [the Verona](https://charm.li/Suzuki/2005/Verona%20L6-2.5L/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1610/) from Daewoo, and [the Mitsubishi Raider](https://charm.li/Mitsubishi/2006/Raider%20V6-3.7L%20SOHC/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P1603/) from Dodge.
- **Geo.** Its 19 titles hold up.

For a dropped code, Otto still says which system the code belongs to, and gives a meaning only as its best knowledge. See [the maker code notes](maker-codes.md).

## Standard code titles

305 of Otto's titles for the standard P0 codes were compared with 67 tables in Honda, GM, and Volkswagen manuals. None is wrong.

## Freeze frame ranges

The Freeze frame screen shades a normal range for some readings and marks a value outside it High or Low. The design doc named no source for them. They were compared with the normal values that eight makers print for a warm idle, in the scan tool lists of 16 cars. Five of seven ranges marked healthy cars High or Low.

| Reading | Range before | Range now | Basis |
| --- | --- | --- | --- |
| Engine speed | 600 to 1,000 rpm | 500 to 1,100 rpm | 500 to 700 rpm on [the 2005 Corvette](https://charm.li/Chevrolet/2005/Corvette%20V8-6.0L%20VIN%20U/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/Scan%20Tool%20Data%2C%20Normal%20Values%20and%20Definitions/Scan%20Tool%20Data%20List%20-%20Powertrain%20System/) and [the 2006 Silverado 1500 6.0](https://charm.li/Chevrolet/2006/Silverado%201500%202WD%20V8-6.0L%20VIN%20N/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/Scan%20Tool%20Data%20List/). The top is the idle test's. |
| Engine load | 15 to 40 % | 1 to 40.5 % | 1 to 4 % on the Silverado, and up to 40.5 % on [the 2007 Impreza](https://charm.li/Subaru/2007/Impreza%20F4-2.5L%20SOHC/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/Engine%20Condition%20Data/) |
| Air flow | 2 to 7 g/s | 1 to 9 g/s | 1 to 3 g/s on [the 2007 Yaris](https://charm.li/Toyota/2007/Yaris%20L4-1.5L%20%281NZ-FE%29/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/Data%20List/), and 3 to 9 g/s on [the 2007 Titan](https://charm.li/Nissan-Datsun/2007/Titan%202WD%20V8-5.6L%20%28VK56DE%29%20Flex%20Fuel/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/CONSULT-III%20Reference%20Value%20in%20Data%20Monitor/) |
| Oxygen sensor voltage | 0.1 to 0.9 V | 0 to 1.0 V | 0.01 to 1.0 V on the Corvette, and 0 to 1.0 V on [the 2006 MX-5](https://charm.li/Mazda/2006/MX-5%20Miata%20L4-2.0L/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/PID%2FData%20Monitor%20Table/) |
| Air-fuel ratio (lambda) | 0.97 to 1.03 | 0.8 to 1.2 | 0.8 to 1.2 on the Yaris and [the 2008 Tundra](https://charm.li/Toyota/2008/Tundra%202WD%20V8-5.7L%20%283UR-FE%29/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/Data%20List%20%2F%20Active%20Test/) |
| Timing advance | 0 to 20° | 0 to 20° | 0 to 14° on the Yaris, and 15 to 20° on the Corvette |
| Fuel trims | -10 to 10 % | -10 to 10 % | The lists disagree, as the next paragraph says. |

For the trims, GM prints values near 0, and [Ford's 2010 F-150](https://charm.li/Ford/2010/F%20150%202WD%20V8-5.4L%20Flex%20Fuel/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/Typical%20Diagnostic%20Reference%20Values/) allows 10 % for the short trim and 20 % for the long one. Mazda allows 25 and 15 %, and [Suzuki's 2004 Aerio](https://charm.li/Suzuki/2004/Aerio%20L4-2.3L/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/Normal%20Scan%20Data%20Values/) 20 and 14.8 %. The range stays at 10 %, where Otto's own lean test starts.

The other lists fit the new ranges: the [2005](https://charm.li/Toyota/2005/Corolla%20L4-1.8L%20%281ZZ-FE%29/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/Data%20List/) and [2009 Corolla](https://charm.li/Toyota/2009/Corolla%20L4-1.8L%20%282ZR-FE%29/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/Data%20List%20%2F%20Active%20List/), [the 2007 Lexus LS 460](https://charm.li/Lexus/2007/LS%20460%20V8-4.6L%20%281UR-FSE%29/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/Data%20List%20%2F%20Active%20Test/Data%20List/), [the 2004 Altima](https://charm.li/Nissan-Datsun/2004/Altima%20L4-2.5L%20%28QR25DE%29/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/With%20Manufacturer%27s%20Scan%20Tool%20%28Consult-II%29/Reference%20Value%20In%20Data%20Monitor%20Mode/), and [the 2008 Focus](https://charm.li/Ford/2008/Focus%20L4-2.0L/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/Typical%20Diagnostic%20Reference%20Values/).

The ranges for an idling engine hold only for a warm gasoline engine. [The 6.6 diesel Silverado](https://charm.li/Chevrolet/2006/Silverado%202500%202WD%20V8-6.6L%20DSL%20Turbo/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/Scan%20Tool%20Data%20List%20%28Engine%20Control%20Module%29/) takes in 32 to 38 g/s at idle, and [the 2007 Prius](https://charm.li/Toyota/2007/Prius%20L4-1.5L%20%281NZ-FXE%29%20Hybrid/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/Data%20List/) idles at 950 to 1,050 rpm, only in its inspection mode. So the screen no longer uses the idle ranges for a diesel, a hybrid, or an engine below 70 °C. It also no longer says that a car with its engine off was idling.

Suzuki warns on its own list that a healthy car can show a value outside it. A mark on this screen is a hint, not a fault.

## OBD port locations

The 21 places where Otto says the port is were compared with the makers' own pages. Four were off:

| Car | Before | Now |
| --- | --- | --- |
| [Mazda MX-5, 2006 to 2015](https://charm.li/Mazda/2008/MX-5%20Miata%20L4-2.0L/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Data%20Link%20Connector/Locations/) | Under the steering column. The source described a car with its wheel on the right. | Left of the steering column, near the driver's door |
| [Jeep Cherokee, 1996 to 2001](https://charm.li/Jeep/1998/Cherokee%202WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Data%20Link%20Connector/Locations/) | Below the steering column | Left of the steering column, near the hood release |
| [Mitsubishi Lancer, 2002 to 2007](https://charm.li/Mitsubishi/2003/Lancer%20L4-2.0L%20SOHC/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Data%20Link%20Connector/Locations/) | Above the pedals | Between the steering column and the center console |
| [Nissan 240SX, 1989 to 1994](https://charm.li/Nissan-Datsun/1992/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Data%20Link%20Connector/Locations/) | Under the dashboard | In the fuse panel inside the car |

No maker's page turned up for the two BMW 3 and 4 Series entries from 2012 on and for the 2011 to 2017 Suzuki Swift. The other 14 hold up.

## Entries that landed the same day

Three pull requests added car entries while the first pass ran, and a fourth added the fluid leak spots. A second pass, finished on 2026-12-22, checked them the same way, against factory manuals, bulletins, and recalls.

| Entries | Checked | Problems fixed | Facts and sources |
| --- | --- | --- | --- |
| Honda, Mazda, and Suzuki, PR 586 | 136 | 41 | [Honda, Mazda, and Suzuki](honda-mazda-suzuki-sources.md#facts-from-other-pages) |
| Mitsubishi, PR 587 | 238 | 30 | [Mitsubishi](mitsubishi-coverage.md#facts-from-other-pages) |
| Jeep Cherokee XJ, PR 587 | 88 | 29 | [Jeep Cherokee XJ](jeep-xj-coverage.md#facts-from-other-pages) |
| Nissan S13 and 240SX, PR 587 | 145 | 28 | [Nissan S13](nissan-s13-coverage.md#facts-from-other-pages) |
| Chrysler playbooks and code titles, PRs 537 and 587 | 101 | 25 | [Codes with two meanings](maker-codes.md#codes-with-two-meanings), [recalls and bulletins](playbook-variants.md#chrysler-recalls-and-bulletins) |
| BMW E36 and E46 repair guides, PR 589 | 136 | 31 | [E36 and E46 guides](bmw-e36-e46.md#repair-guides) |
| BMW E36 and E46 bulletins, owner reports, playbooks, and codes, PR 589 | 177 | 37 | [E36 and E46 bulletins](bmw-e36-e46.md#bulletins), [playbook sources](playbook-sources.md#bf-bmw-codes-shared-sources), [BMW's own codes](bmw-fault-memory.md#what-otto-hears) |
| BMW B46, B48, and B58, PR 589 | 300 | 17 | [B46, B48, and B58](bmw-b48-b58.md#findings-from-bmw-bulletins) |
| Fluid leak spots, PR 600 | 27 rows | 7 | [Fluid leaks](fluid-leaks.md#the-spots) |

The counts of checked claims were made by hand, and those for Nissan and for the last two BMW rows are rounded.

The worst ones:

- The Miata timing belt guide swapped the marks of the two cam gears and the two turn counts. A belt set that way puts the cams out of time.
- Three Mitsubishi fluid guides had the user run the engine and move the lever while the car stood on jack stands.
- The Outlander and Lancer transmission guides named one fluid for every year. Mitsubishi changed the CVT fluid for 2012 and the V6 fluid for 2010.
- The Outlander 2.4 spark plug guide gave the torque of the V6.
- Free safety recalls were missing: the Civic Type R fuel pump, the CR-V shift lever that may not reach Park, the ignition switch of the 1998 to 2000 Civic, the MX-5 fuel pump, and Mitsubishi's engine relays and brake light switch.
- So were these: debris that can catch fire on [the 2000 and 2001 Cherokee](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=02V104000), an electric fan that can catch fire on [the 2001 BMW E46](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=01V206000), a starter that can catch fire on [the BMW 330i and 430i](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=25V636000), and fan blades that can break off on [the 2000 and 2002 Grand Cherokee](https://api.nhtsa.gov/recalls/campaignNumber?campaignNumber=06V199000).
- Four free emissions recalls for the BMW E36 and E46 were missing: the thermostat, the crankshaft sensor, the oxygen sensors, and the ignition coils. NHTSA's recall list does not have them, so Otto's recall lookup misses them too.
- The E46 cooling guide took the reinforcement plate off and never put it back.
- The E46 VANOS guide did not say that a spring can throw the exhaust cover off.
- The E46 VANOS advice cited a thread for worn seals. In that thread the seal kit did not cure the car. A chain guide had snapped and the camshaft timing was off.
- The KA24DE guide did not warn that the upper timing chain can jump a tooth when the front cover goes back on.
- The Cherokee crankshaft sensor guide gave the torque for two bolts to a sensor that has one, which needs far less and a paper spacer.
- The BMW X3 M and X4 M counted as B58 cars. Their engine takes another oil and another filter.
- Chrysler's P1744 was only a failed solenoid. On a Compass or Patriot with the CVT, it means that the transmission is overheating.
- E46 owners were told to replace the leak check module. BMW found that most of the modules its dealers replaced were good.
- Honda's P1162 and P1751 had wrong titles, and Mitsubishi's P1247 and P1740 had titles that fit only some of the cars.

Six habits caused most of them:

- One model year stretched over later years.
- A bulletin known only from a one-line summary.
- A free repair left out.
- A step left out that the source gives.
- One meaning of a code used for every engine of that maker.
- A page cited for more than it says.

The second pass also replaced the last weak BMW sources: the E46 Vault pages, BMW Tuning, a BMW CCA page that needs a membership, and a thread about the turbo N54 that was cited for the N52. The better pages changed one entry and removed another. N52 water pumps fail between about 75,000 and 120,000 miles, not around 80,000. No owner's report of a cracked B46 or B48 charge pipe turned up, so Otto no longer names that pipe.

Then two fresh readers tried to prove about 280 of the new claims wrong. Twelve did not hold, and are now fixed. The worst were an E46 cooling step that left the electric fan plugged in, and a 2001 Sebring and Stratus recall that named the wrong body styles.

## Kevin's picks

Kevin picked these five changes on 2026-12-21. Each one changes what a test concludes or what the app reminds people of.

1. **Brake pad reminder.** Otto said every 25,000 miles or 24 months, and now says 12,000 miles or 12 months. Every maker schedule that was read is shorter than the old number: [Honda](https://techinfo.honda.com/rjanisis/pubs/om/PI0303/PI0303O00274A.pdf) 15,000 miles or a year, [Kia](https://ownersmanual.kia.com/full_webhelp/MQ4A/2021/en_US/topics/chapter7_5_1.html) 7,500 miles or a year, [Mazda](https://mazda.ca/en/digital-owners-manual/2019/cx-9/contents/07020301.html) 10,000 km or 6 months, and [Lexus](https://assets.sia.toyota.com/publications/en/omms-s/L-MMS-24RCF/pdf/L-MMS-24RCF.pdf) 5,000 miles or 6 months. The oil and tire rotation reminders hold up.
2. **Thermostat test.** It called 85 °C normal and less than 71 °C stuck open, for every car. A healthy Honda can hold less than 85 °C. The test and the freeze frame's coolant band now use [the opening range of each make](playbook-sources.md), and judge a thermostat 11 °C under it, as [California's rule](https://www.law.cornell.edu/regulations/california/13-CCR-1968.2) does.
3. **Battery voltage band.** The app marked a running car outside 13.2 to 14.8 V as low or high. Healthy cars with smart charging leave that band. [GM](https://gearsmagazine.com/magazine/high-output-a-look-at-todays-charging-systems/) runs 11.5 to 15.5 V, and [Honda](https://www.vehicleservicepros.com/industry-news/service-repair/article/53084317/what-makes-todays-charging-systems-smart) goes down to 12.4 V. The app now shows the voltage without a normal band.
4. **Leak spots with weak sources.** Some spots rested only on pages that AI or a content farm wrote, which fails Kevin's bar for owner reports. [Those are gone](vacuum-leak-spots.md#not-covered), and the rest now cite the makers' own diagnosis pages.
5. **F-150 engine choice.** NHTSA's VIN decoder does not say whether a 2015 or 2016 F-150 with the 3.5 has turbos, so Otto asked. He now reads it from the eighth character of the VIN.

A sixth change also alters what a test concludes, and Kevin did not pick this one. The idle test called a warm idle below 600 rpm low, and now does so below 500 rpm. GM prints 500 to 700 rpm for [the 2005 Corvette](https://charm.li/Chevrolet/2005/Corvette%20V8-6.0L%20VIN%20U/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/Scan%20Tool%20Data%2C%20Normal%20Values%20and%20Definitions/Scan%20Tool%20Data%20List%20-%20Powertrain%20System/) and [the 2006 Silverado 1500 6.0](https://charm.li/Chevrolet/2006/Silverado%201500%202WD%20V8-6.0L%20VIN%20N/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/Scan%20Tool%20Data%20List/), and Toyota prints 550 to 650 rpm for [the 2007 Yaris](https://charm.li/Toyota/2007/Yaris%20L4-1.5L%20%281NZ-FE%29/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Scan%20Tool%20Testing%20and%20Procedures/Data%20List/) with a manual transmission. Kevin can turn it back.

## Left for Kevin

The app has not changed for this one.

**Thresholds with no source.** These numbers are Otto's own: the converter test's voltage limits, the oxygen sensor test's percentiles, the airflow limits of 0.5 and 100 g/s, the throttle limits of 4 and 96 %, and the 20 % share that names one misfiring cylinder. No page contradicts them. Recommended: keep them, and check them on real cars.

## Not checked

- GM's bulletins behind a sign-in.
- 88 titles that no maker's list or repair page showed: 69 of GM's, 12 of Mazda's, and 7 of Toyota's, Chrysler's, and Mitsubishi's. Most of Mazda's repair pages are pictures, so its titles were compared with the Mazda column of [Ford's list](https://cdn.shopify.com/s/files/1/0067/5813/7919/files/Ford_Master_DTC_List.pdf).
- The code pages of the 1997 Ford Probe, and some of the 1998 Eclipse 2.0 and the 2010 Mini Cooper. Their titles are pictures, or the page did not load.
- Codes that the public list lacks. BMW's 2007 to 2012 manuals, for example, list about 290 P1 codes that have no title yet.
- Most repair costs.
- How the live tests read a hybrid. Its engine starts, stops, and changes speed by itself, so a test at idle may call a healthy one high.
- The match between BMW's own cam timing faults and the standard P codes, which is inferred.
- Whether dealers still honor BMW's and Chrysler's older emissions recalls. Otto tells the owner to ask.
