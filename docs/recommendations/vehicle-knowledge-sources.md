# Recommendation: vehicle knowledge sources for Otto

Status: recommendation for [#111](https://github.com/kevinmyo-code/carwiz/issues/111), not decided. Kevin chooses the sources. Every fact was read on 2026-12-13 unless it says otherwise. This page is not legal advice. Each claim carries one of these labels where it matters:

- **checked**: read on the owner's own page, or seen in a live call or a downloaded file.
- **secondary**: from a news story, a search summary, or a third party. Not confirmed on the owner's page.
- **estimate**: arithmetic on the figures here, with the method stated.

## Summary

- Start with the free NHTSA data: recalls, manufacturer communications (technical service bulletins, or TSBs), and complaints. It is US government data with no key and no fee. It covers every US model in one bulk load.
- The TSB summaries are the best find. Of 73,937 bulletins received from 2020 to 2024, 6,437 name a trouble code in their summary (checked, counted in the flat file). Otto can match the car's codes to the maker's own bulletins for that model.
- Store complaints as counts per make, model, year, and component. Do not store complaint text in the first slice. The text holds personal details, and nobody has checked who owns it.
- Put it in Postgres on the existing RDS instance. Use plain tables and Postgres full-text search first. Add pgvector only when a source with long narrative text arrives. The first slice needs no vectors.
- No open source of maintenance intervals or fluid specs was found. Every source found is paid, and the ones with readable terms forbid storing the data or exclude consumer apps.
- Leave out Reddit, forums, and YouTube. Reddit's terms need a commercial deal for this use, and Reddit is closing its public Data API by March 2027 (secondary). YouTube lets an app download captions only for videos it may edit (checked).
- Singapore has no bulk recall data that was found. LTA offers a lookup by vehicle number only. NHTSA data covers a Singapore car only when the same model is sold in the US.

## What Otto needs

The issue asks for structured facts per make, model, year, and engine, plus owner reports and repair write-ups searchable by meaning. Otto then cites what it found in plain words and says how sure it is.

[The architecture](../architecture.md#fast-turns) adds a speed rule. A tool call reads local data, and the car's facts are loaded before the user speaks. A knowledge lookup must follow that rule, or it costs a network round trip inside the 1,000 ms turn.

## Sources compared

"Store and serve" means a commercial app may keep a copy on its server and give it to users. "Train" means using it to train or tune a model.

| Source | Gives Otto | Coverage | Access | Cost | Store and serve | Train | Verdict |
| --- | --- | --- | --- | --- | --- | --- | --- |
| NHTSA recalls | Safety recalls with defect, risk, and fix | US, since 1967 | API and daily flat files | Free | Yes, US government work | Yes | Use first |
| NHTSA manufacturer communications | TSB summaries, often with trouble codes | US, since 1995 | Daily flat files. No API found. | Free | Unclear. Summaries look maker-written. | Unclear | Use first |
| NHTSA complaints | Owner reports with component, mileage, and text | US, since 1995 | API and daily flat files | Free | Counts yes. Text unclear. | Unclear | Counts only |
| NHTSA investigations | Open and closed defect investigations | US | API without vehicle filter, flat file | Free | Yes | Yes | Later |
| vPIC | VIN decode, already used | US-market VINs from 1981 | API, standalone database | Free | Yes | Yes | Keep |
| EPA fuel economy | MPG, engine, transmission, fuel type per model | US | Web service, CSV and XML download | Free | Yes, public domain | Yes | Later |
| obdex codes | Generic code titles, already vendored | SAE generic codes | In repo | Free | Yes, CC0 | Yes | Keep |
| Maintenance and fluid APIs | Schedules, fluids, repairs | Mostly US | Paid APIs | Per call | No, where terms were read | No | Not now |
| ALLDATA, Mitchell 1, Identifix, MOTOR, Autodata | OEM repair procedures and data | US, EU | Licence deals | Not public | Not shown for consumer apps | No | Ask later |
| Reddit | Owner discussion | Global | Data API, closing | Deal needed | No, without a deal | No | Leave out |
| Forums | Owner discussion | Global | Scraping | Free to read | Per forum terms, not checked | No | Leave out |
| YouTube captions | Repair video text | Global | Data API | Free quota | No | No | Leave out |
| LTA Singapore | Recall lookup | Singapore | Web lookup by vehicle number | Free | Not checked | Not checked | Link only |
| UK MOT history API | Test results and failures per vehicle | Great Britain, Northern Ireland | API with key | Free | Not confirmed | Not confirmed | Only for UK users |

## Source notes

### NHTSA recalls, complaints, communications, and investigations

- **API.** `api.nhtsa.gov` answered with no key on 2026-12-13 (checked). `recalls/recallsByVehicle?make=honda&model=accord&modelYear=2012` returned 8 recalls. `complaints/complaintsByVehicle` with the same car returned 383 complaints. `recalls/campaignNumber` and `complaints/odinumber` also worked. Recall dates come as day/month/year and complaint dates as month/day/year (checked).
- **Investigations.** `api.nhtsa.gov/investigations` ignored the make and model year filters and returned all 4,196 records each time (checked). The records carry no make or model field. Use the flat file instead.
- **Flat files.** The files under `static.nhtsa.gov/odi/ffdd/` are tab or comma separated, and each has a data dictionary (`CMPL.txt`, `RCL.txt`, `TSBS.txt`). Each file read was rebuilt on 2026-12-12 (checked from `last-modified`).

| File | Download | Unzipped | Rows | Counted |
| --- | --- | --- | --- | --- |
| `cmpl/FLAT_CMPL.zip` | 379 MB | 1.63 GB | 2,277,123 | 1,639,603 complaints, 803 MB of complaint text |
| `rcl/FLAT_RCL_POST_2010.zip` | 15 MB | 315 MB | 249,324 | 15,483 recall campaigns |
| `tsbs/MFR_COMMS_RECEIVED_2020-2024.zip` | 12 MB | 126 MB | 430,626 | 73,937 communications, 18 MB of summaries, 6,437 that name a trouble code |

- **Keys.** Recalls, communications, and complaints are keyed by make, model text, and model year. None of the three files has an engine field (checked in the data dictionaries). Complaints carry the number of cylinders, fuel type, and drive train that the owner reported.
- **Personal data in complaints.** The complaints file holds the owner's city and state, the first 11 characters of the VIN, dealer details, and, since 2026-04-30, a vehicle operator name field (checked in `CMPL.txt`). That field was filled in 63 rows (checked). The free text can hold anything the owner typed.
- **TSBs.** The communications file was renamed from `TSBS.txt` to `MfrComms.txt` in May 2024. The summary field grew to 4,000 characters. The CSV gives one row per document per make and model, with the model years in one field. The tab-separated file gives one row per product and component (checked in `TSBS.txt`).
- **Rights.** Work by the US government has no US copyright under [17 U.S.C. 105](https://www.copyright.gov/title17/92chap1.html#105). The data.gov entry for the TSB file lists its rights as "public" (checked). Recall summaries are written from the maker's Part 573 report, and TSB summaries read like the maker's own bulletin text. Complaint text is written by members of the public. No page was found that grants a licence for those texts. [KEVIN: ask a lawyer whether Otto may store and quote TSB summaries and complaint text.]
- **Shutdown news.** None found for these APIs or files in a search on 2026-12-13. The NHTSA datasets page at `nhtsa.gov` refused this session with "Access Denied", so its own terms text was not read.

### vPIC

Both phones already call `DecodeVinValues` (see `VpicAnswer.kt`). The vPIC FAQ says no licence or registration is needed and that the API has no daily limit. It asks that large batch jobs run at night US Eastern time or on weekends, and says the servers handle 1,000 to 2,000 calls a minute (checked). This corrects [the architecture](../architecture.md#what-otto-knows-about-each-car), which says vPIC has unpublished quotas. The vPIC API page also offers standalone databases for download (checked). Search snippets say the vPIC portal FAQ shows version 4.06, updated 2026-06-13 (unconfirmed: search snippets only).

### EPA fuel economy data

fueleconomy.gov offers a REST web service and a vehicle CSV and XML download (secondary, from a search summary). The EPA data licence page says EPA data is public domain under 17 U.S.C. 105 unless stated otherwise (checked). The site refused every connection from this session, so its own terms and update rate were not read. A search found no shutdown news, and it found that the 2026 guide is updated weekly (secondary). It adds engine size, transmission, and fuel type per model, which can help fill a gap that vPIC leaves. It holds no repair data.

### Maintenance intervals and fluid specs

No open source was found. The candidates are below.

- **CarMD.** Its developer pages describe a maintenance endpoint by VIN or by year, make, and model with mileage, covering US vehicles from 1996 (secondary). Its pages and API host refused this session, so pricing and terms were not read.
- **Vehicle Databases.** Its pricing PDF lists a Vehicle Maintenance API and a Vehicle Repairs API on credit plans from $100 a month for 500 credits (checked). Its terms forbid caching or storing any of its content and forbid bulk download (checked). Otto could only call it live for each car.
- **MOTOR Maintenance Schedules.** Sold to shops, fleets, and shop software makers. See MOTOR below.
- **CarQuery.** `carqueryapi.com` did not answer from this session. Its terms and data could not be checked.
- **Owner's manuals.** The maker writes and owns each manual. No maker licence for app use was found. A user could show Otto a page of their own manual by photo, which the call already supports.

[KEVIN: maintenance intervals and fluid specs need a paid source. Decide whether v1 needs them, or whether Otto answers from the model's general knowledge and says so.]

### OBD trouble codes

carwiz ships `shared/obd/dtc/sae-generic-codes.csv`, 9,533 generic code titles from obdex under CC0. CC0 allows commercial use and asks for no attribution. See [the third-party notices](../../THIRD_PARTY_NOTICES.md). `tools/vendor/vendor_obdex_codes.py` refreshes it. Manufacturer codes come from `shared/obd/dtc/maker-codes.csv`, 2,944 titles in 16 make families from the MIT-licensed dtc-database, which does not say where its titles came from. `tools/vendor/vendor_maker_codes.py` refreshes it, and Otto gives each title as the likely meaning, to be confirmed by a dealer. The TSB summaries above add the link from a code to a model's known issues.

### Reddit and forums

- Reddit's [Data API Terms](https://redditinc.com/policies/data-api-terms), last revised 2026-07-20, need a separate agreement for commercial use. They forbid deriving revenue from the API without written approval. They grant no right to train a model on user content without the rights holders' permission (checked). On termination the app must delete stored content and anything derived from it (checked). The [Developer Terms](https://redditinc.com/policies/developer-terms), last revised 2026-03-24, forbid training models on Reddit data without permission (checked).
- TechCrunch reported on 2026-09-30 that Reddit ends public Data API access in March 2027. Unregistered apps lose access after 2027-01-12 (secondary). New requests reportedly closed on 2026-10-31 (unconfirmed: search snippets only).
- Forum posts belong to their writers, and most forums set their own terms. No forum was checked one by one. A licensed deal would be needed for each site.

### YouTube transcripts

- [`captions.download`](https://developers.google.com/youtube/v3/docs/captions/download) "requires permission to edit the video's captions" (checked, page updated 2026-12-03). Otto cannot fetch captions of other people's videos through the API.
- The [developer policies](https://developers.google.com/youtube/terms/developer-policies), updated 2026-11-06, forbid scraping YouTube or using scraped data. They forbid storing copies of audiovisual content without approval. They cap stored non-authorized data at 30 days (checked).

### Paid repair data

None of these vendors publishes a price, and none publicly offers a licence for a consumer voice app.

- **MOTOR Information Systems.** DaaS is a REST API with a developer sandbox (secondary). A legacy MOTOR terms page says its fees for the Estimating and Quick Service packages exclude consumer-facing apps, parts e-commerce, and parts retailers (secondary, from a search summary. The page refused this session). Another MOTOR page lists packages for "vehicle owners" (checked). MOTOR TruSpeed Repair is a white-label OEM repair product with an API (checked).
- **ALLDATA.** Licenses repair data from carmakers and sells it to shops, plus an API for authorised partners in Europe (secondary).
- **Mitchell 1 ProDemand.** Has an API request form for third-party integrations. No terms are public (secondary).
- **Identifix Direct-Hit.** A database of confirmed technician fixes. No licence or API was found (secondary).
- **Autodata, owned by Solera.** Its developer site lists service schedules, repair times, and oil data APIs, with data licensed from over 170 makers (secondary). No price is public.
- **Vehicle Databases and CarMD.** See maintenance intervals above.

[KEVIN: decide whether to ask MOTOR, ALLDATA, and Autodata for a consumer-app quote. Ask each one whether the data may be stored, served by voice, and used by an AI model.]

### Singapore and other regions

- **Singapore.** LTA's [vehicle recall page](https://onemotoring.lta.gov.sg/content/onemotoring/home/owning/vehicle-recall.html) points to the Electronic Vehicle Recall System, a lookup for one vehicle (checked that the page exists, updated 2026-01-26). No bulk recall dataset was found on data.gov.sg or LTA DataMall. data.gov.sg has car population and new registrations by make, under the Singapore Open Data Licence (secondary). Those help choose which makes to cover first. They hold no faults.
- **NHTSA for Singapore cars.** A model sold in both markets matches by make, model, and year. A model sold only in Asia or Europe does not match (estimate, from how the files are keyed). Recalls can differ by market.
- **United Kingdom.** The [MOT history API](https://documentation.history.mot.api.gov.uk/) needs registration, allows 500,000 calls a day, and replaced the old API (checked). The site's footer applies the Open Government Licence to its pages. Whether the API data is under it was not confirmed. It looks up one vehicle by registration. It helps only if Otto has UK users. GOV.UK has a recall lookup page (checked), and no bulk file was found.
- **European Union.** Safety Gate publishes weekly product alerts, which include some vehicles, as XML (secondary). Not checked further.

[KEVIN: which markets come first after the US. This decides whether Otto needs a recall source outside NHTSA.]

## Storage shape

### Tables

Key every row by the same vehicle key: make, model, and model year, with engine nullable. NHTSA data has no engine field, so its rows leave it empty. A paid source could fill it later.

| Table | Holds | Filled from |
| --- | --- | --- |
| `vehicle_models` | One row per make, model, and year, with the normalised names | Every source |
| `model_aliases` | A vPIC name that differs from the NHTSA name for the same model | Hand-checked, for the test cars first |
| `recalls` | Campaign number, component, defect, risk, fix, report date | `FLAT_RCL` |
| `recall_models` | Which models and years a campaign covers | `FLAT_RCL` |
| `bulletins` | Document id, date, type, component, summary | `MfrComms` |
| `bulletin_models` | Which models and years a bulletin covers | `MfrComms` |
| `bulletin_codes` | Trouble codes found in a bulletin summary | A pattern match in the import |
| `complaint_counts` | Count and newest date per model, year, and component, with crash and fire counts | `FLAT_CMPL`, aggregated in the import |
| `source_imports` | Each import: source, file date, rows, result | The import job |

`complaint_counts` stores no text, VIN fragment, place, or name.

### Text search

Postgres full-text search, a `tsvector` column with a GIN index, covers the first slice. The texts are short and full of exact terms, such as part names and trouble codes, where keyword search works well.

Add pgvector when long narrative text arrives, such as complaint text, licensed repair write-ups, or owner reports. RDS lists pgvector, extension name `vector`, for PostgreSQL 18 (secondary). `carwiz-db` runs 18.3, so check with `SELECT * FROM pg_available_extensions WHERE name = 'vector';` before relying on it.

### Cost

Method: about 4 bytes of English per token. `gemini-embedding-2` costs $0.20 per 1M input tokens, or $0.10 in batch, on the paid tier (checked, [Gemini pricing](https://aistudio.google.com/docs/pricing)). RDS prices are for `us-east-2`, from the AWS price list file. gp3 storage is $0.115 per GB-month, from [the running costs](running-costs.md).

| Size | What is stored | Embedding, one time | Database | Monthly change |
| --- | --- | --- | --- | --- |
| First slice | Recalls, bulletins, complaint counts, no vectors | $0 | Existing `db.t4g.micro`, about 1 GB more disk (estimate) | About $0.12 |
| Bulletin vectors | 74,000 bulletin summaries from 2020 to 2024, about 4.5M tokens | About $0.90 | Existing instance. 74,000 vectors of 768 numbers are about 230 MB as floats. | About $0.03 |
| All complaint text | 1.64M complaints, about 200M tokens | About $40, or $20 in batch | About 5 GB of vectors as floats, 2.5 GB as `halfvec`. The index does not fit in 1 GB of memory, so the instance grows. | `db.t4g.small` (2 GB) adds $11.68. `db.t4g.medium` (4 GB) adds $35.77. |

The 768-number vector size assumes the model can return shorter vectors. That was not checked for `gemini-embedding-2`.

Alternatives:

- **Amazon S3 Vectors.** Billed per GB stored and per request. The price list shows $0.0000025 per query request in `us-east-2` (checked). Storage and data-scanned prices were not read. It adds a second store and a second query path for Rails.
- **A managed vector database,** such as OpenSearch Serverless or Pinecone. Not priced here. Each adds a vendor, a key, and a bill for a few hundred thousand vectors that Postgres already holds.

Recommendation: stay on Postgres on the existing RDS instance. Revisit only if complaint text or a licensed source pushes the vectors past the instance's memory.

## The first slice

The slice runs end to end for the test cars: Rails imports the NHTSA files, serves one car's knowledge, and Otto cites it in a call.

### What it reads

1. `rcl/FLAT_RCL_POST_2010.zip`, recalls since 2010.
2. The `tsbs/MFR_COMMS_RECEIVED_*` five-year files, bulletin summaries.
3. `cmpl/FLAT_CMPL.zip`, reduced to counts per model, year, and component.

Pre-2010 files come later if the test cars need them. [KEVIN: confirm the test cars and their model years.]

### How Rails ingests it

- A job, `NhtsaImport`, downloads each file to disk and streams it line by line. The complaints file is 1.63 GB unzipped and the container has 1 GB of memory, so the job never loads a whole file.
- It writes into staging tables, then swaps them into place in one transaction. A failed import leaves the old data and records the failure in `source_imports`. It never leaves an empty table that reads as "no recalls".
- It runs weekly. NHTSA rebuilds the files daily, and a week is fresh enough for recalls that take months to reach owners (estimate). [KEVIN: import the NHTSA files weekly or daily.]
- It runs in the Rails container from a scheduled job or a manual workflow like `deploy-backend.yml`. [KEVIN: where the import runs.]
- Quality review: the import logs counts per file, and a test checks the test cars against the live NHTSA API. [KEVIN: who reviews the answers Otto gives from this data before testers hear them.]

### The endpoint

`GET /vehicle_knowledge?make=HONDA&model=ACCORD&model_year=2012&codes=P0420,P0171`

- It sends `Authorization: Bearer <token>`, like the other endpoints. It does not count as a voice turn.
- It takes make, model, and year from the car's details, not the VIN. The VIN never leaves the phone for this call.
- It answers `200` with `matched_as` (the vehicle key it found, or `none`), `recalls`, `bulletins` (with the codes each one names), `complaints` (the total and the top components), and `sources` (each source with its file date).
- It answers `404` with `matched_as: none` when the model is not in NHTSA data. That differs from a match with no recalls. It answers `503` when no import has succeeded, so Otto never says "no recalls" because the import failed.

### The port in `shared/voice`

`VehicleKnowledge` sits beside `CarTools` and follows the ports rule in [the code structure rule](../../.claude/rules/code-structure.md#ports-and-adapters). `shared/voice` owns the interface and its result types, and imports only `shared/model`.

```kotlin
interface VehicleKnowledge {
	suspend fun lookUp(car: CarDetails, codes: List<String>): KnowledgeLookup
}

sealed interface KnowledgeLookup {
	data class Found(val pack: KnowledgePack) : KnowledgeLookup
	data object ModelNotCovered : KnowledgeLookup
	data class Failed(val reason: String) : KnowledgeLookup
}
```

- `KnowledgePack` holds recalls, bulletins, and complaint counts as domain types. Each item carries its `Evidence` kind and its source date. No JSON type from Rails crosses the interface.
- `BackendVehicleKnowledge` in `androidApp` is the adapter. It calls the endpoint with the install token and parses the answer into `KnowledgePack`.
- `commonTest` gets a fake `VehicleKnowledge`, and the tool logic is tested against it.
- The call warm-up looks up the pack once the car is known, so the pack is ready before the user speaks. The phone keeps the pack for the car for 7 days. [KEVIN: how long the phone may keep a car's knowledge pack.]
- A new `OttoTool`, `look_up_known_issues`, reads the cached pack with optional `codes` and `topic` parameters. It never calls Rails inside a turn. Both are `ParameterType.Text`, which `OttoTool` already has.

### How Otto cites it and says how sure it is

Encode the strength of each finding in a type, not in prompt prose. The tool answer gives Otto the kind, the match, and the source, and `OttoBrief` gives one rule per kind.

| `Evidence` | What it means | How Otto says it |
| --- | --- | --- |
| `Recall` | The maker filed a safety recall with NHTSA. | "Honda recalled 2012 Accords for the passenger air bag. Not every car is included, so check your VIN on the NHTSA recall site." |
| `MakerBulletin` | The maker told dealers how to fix a known issue. | "Chevrolet has a dealer bulletin for code P0299 on 2014 Cruzes. That means the maker knows the problem, not that your car has it for sure." |
| `OwnerReports` | Owners reported it to NHTSA. Not verified. | "Owners filed 383 reports with the US safety agency about this model. Brakes come up most. These are owner reports, not confirmed faults." |
| `GeneralKnowledge` | No source found. The model answers from training. | "I don't have a record on this for your car. From what I know in general..." |

The match adds a second qualifier. An exact make, model, and year match is stated plainly. A match on make and model only, or a car whose market is outside the US, makes Otto say the record may not apply to this car. Otto names the source in plain words, such as "the US safety agency" or "a Honda dealer bulletin", and never reads a campaign number unless asked.

## Decisions for Kevin

- [KEVIN: approve NHTSA recalls, bulletins, and complaint counts as the first sources.]
- [KEVIN: ask a lawyer whether Otto may store and quote TSB summaries and complaint text.]
- [KEVIN: maintenance intervals and fluid specs need a paid source. Decide whether v1 needs them, or whether Otto answers from the model's general knowledge and says so.]
- [KEVIN: decide whether to ask MOTOR, ALLDATA, and Autodata for a consumer-app quote. Ask each one whether the data may be stored, served by voice, and used by an AI model.]
- [KEVIN: which markets come first after the US. This decides whether Otto needs a recall source outside NHTSA.]
- [KEVIN: confirm the test cars and their model years.]
- [KEVIN: import the NHTSA files weekly or daily.]
- [KEVIN: where the import runs.]
- [KEVIN: who reviews the answers Otto gives from this data before testers hear them.]
- [KEVIN: how long the phone may keep a car's knowledge pack.]

## Not confirmed

- NHTSA's own terms of use for its datasets page. `nhtsa.gov` refused this session.
- Whether TSB summaries and recall summaries are maker text with copyright, and who owns complaint text.
- fueleconomy.gov's terms and update rate. The site refused this session.
- CarMD pricing and terms, and whether CarQuery still runs.
- MOTOR's exclusion of consumer apps. It comes from a search summary of a legacy page that refused this session.
- Reddit's shutdown dates. They come from TechCrunch and other outlets, not from Reddit's own posts, which were not read.
- Whether the MOT history API data is under the Open Government Licence.
- That vPIC model names match NHTSA recall model names. Check the test cars first.
- pgvector's version on RDS PostgreSQL 18.3, and the vector sizes `gemini-embedding-2` can return.

## Sources

Read on 2026-12-13.

- NHTSA API, live calls: https://api.nhtsa.gov/recalls/recallsByVehicle, https://api.nhtsa.gov/complaints/complaintsByVehicle, https://api.nhtsa.gov/investigations
- NHTSA flat file dictionaries: https://static.nhtsa.gov/odi/ffdd/rcl/RCL.txt, https://static.nhtsa.gov/odi/ffdd/cmpl/CMPL.txt, https://static.nhtsa.gov/odi/ffdd/tsbs/TSBS.txt
- NHTSA flat files counted: `FLAT_CMPL.zip`, `FLAT_RCL_POST_2010.zip`, and `MFR_COMMS_RECEIVED_2020-2024.zip` under https://static.nhtsa.gov/odi/ffdd/
- data.gov TSB entry: https://catalog.data.gov/dataset/nhtsas-office-of-defects-investigation-odi-technical-service-bulletins-system-tsbs-downloa
- 17 U.S.C. 105: https://www.copyright.gov/title17/92chap1.html#105
- vPIC FAQ: https://vpic.nhtsa.dot.gov/api/home/index/faq
- EPA data licence: https://edg.epa.gov/EPA_Data_License.html
- Vehicle Databases pricing and terms: https://vehicledatabases.com/pricing, https://vehicledatabases.com/terms-and-conditions
- Reddit Data API Terms: https://redditinc.com/policies/data-api-terms
- Reddit Developer Terms: https://redditinc.com/policies/developer-terms
- TechCrunch on Reddit's API, secondary: https://techcrunch.com/2026/09/30/reddit-is-killing-rss-feeds-ending-public-api-access-because-of-ai-bots/
- YouTube captions.download: https://developers.google.com/youtube/v3/docs/captions/download
- YouTube developer policies: https://developers.google.com/youtube/terms/developer-policies
- MOTOR TruSpeed Repair: https://motor.com/products/motor-truspeed-repair
- MOTOR DaaS packages, secondary: https://legacy-www.motor.com/?p=14641
- Autodata developer site, secondary: https://developer.autodata-group.com/
- ALLDATA partner program, secondary: https://www.alldata.com/eu/en/partner-program
- LTA vehicle recall: https://onemotoring.lta.gov.sg/content/onemotoring/home/owning/vehicle-recall.html
- data.gov.sg car population by make, secondary: https://data.gov.sg/datasets/d_20d3fc7f08caa581c5586df51a8993c5/view
- MOT history API and its rate limits: https://documentation.history.mot.api.gov.uk/, https://documentation.history.mot.api.gov.uk/mot-history-api/rate-limits/
- GOV.UK recall check: https://www.gov.uk/check-vehicle-recall
- Gemini API pricing: https://aistudio.google.com/docs/pricing
- RDS PostgreSQL extensions, secondary: https://docs.aws.amazon.com/AmazonRDS/latest/PostgreSQLReleaseNotes/postgresql-extensions.html
- AWS price list files: `rds/USD/current/rds-postgresql-ondemand.json` and `s3/USD/current/s3.json` under https://b0.p.awsstatic.com/pricing/2.0/meteredUnitMaps/
