# Running costs at 10, 100, and 1,000 users

Status: estimate. Kevin decided on 2026-12-11 that the voice cascade runs on Gemini only: speech-to-text, the text model, and text-to-speech. Cartesia is a later option, only if Gemini speech feels too slow. Since 2026-12-20 the apps no longer call Gemini. Every call uses [direct voice](../direct-voice.md): Cartesia Ink and Sonic, and Claude Haiku 5.5 at Anthropic since 2026-12-23. The voice figures below are the Gemini estimate. Kevin decided on 2026-12-11 that Rails runs on Lightsail containers, so the Fargate column is a comparison only. He also decided that Postgres runs on RDS `db.t4g.micro`, Single-AZ, encrypted at rest, so the Lightsail database figures are a comparison only. Prices were read on 2026-12-11 from the official pages in [Sources](#sources). AWS prices are in USD. carwiz runs in US East (Ohio), `us-east-2`, decided on 2026-12-12. The figures were first read for US East (N. Virginia). On 2026-12-12 the AWS price list files gave the same rates for both Regions. The NAT gateway rate was not compared. See [Not verified](#not-verified).

## Summary

| Users | Calls a month | Backend, Lightsail | Voice, all Gemini, from 2027-01-01 | Total | Total with ECS on Fargate instead |
| --- | --- | --- | --- | --- | --- |
| 10 | 100 | $41 | $7 | $48 | $58 |
| 100 | 1,000 | $41 | $69 | $110 | $120 |
| 1,000 | 10,000 | $43 | $688 | $731 | $742 |

- Voice costs about $0.069 a call, or $0.69 a user each month, at the 2027 Gemini text-to-speech price.
- Gemini text-to-speech doubles in price on 2027-01-01. Before then a call costs $0.047, and the voice column is $5, $47, and $472.
- Text-to-speech is 63% of the voice cost at the 2027 price.
- The backend stays near $41 a month up to 1,000 users. One small container and one small database carry that load.
- The backend column uses the $30 Lightsail database plan, because the architecture says that the backend encrypts data at rest. The $15 plan is not encrypted. With it, each backend figure drops by $15. The chosen RDS `db.t4g.micro` with 20 GB costs $13.98 a month, so each backend figure drops by about $16 from this column (estimate).

## Assumptions

- Each user makes 10 calls a month. Each call lasts 3 minutes.
- A call has 8 user turns and 12 model requests, because some turns call a tool and need a second request.
- The user speaks for 1.2 minutes of each call. Only that audio streams to speech-to-text, because LEGION opens one stream per utterance (`StreamingGeminiStt.kt`).
- Each model request sends a 16,000-token fixed prefix that hits the cache, 2,000 fresh tokens, and gets 100 tokens back. Otto aims for a smaller prompt than LEGION's 16,600 tokens, so this is a high estimate.
- One memory request after each call sends 4,000 tokens and gets 300 back.
- Otto speaks 1,200 characters a call, about 1.6 minutes of audio. Cartesia says that one minute is about 750 characters.
- Each user uploads 10 files of 1 MB a month and keeps them. The S3 figures assume 12 months of files. Each user downloads 30 MB a month.
- Turn records and synced data stay under 20 GB of Postgres. A call's transcript and tool results are about 20 KB, so 1,000 users add about 200 MB a month (estimate).
- No paid plan, reserved capacity, or savings plan is used. Taxes and the domain name are left out.

## Voice per call

Otto uses Gemini for all three steps. The models below are LEGION's choices at commit `d5d0cd8`, which Otto starts from. Which Gemini model serves each step can still change.

| Step | Model | Usage per call | Price | Cost per call |
| --- | --- | --- | --- | --- |
| Speech-to-text | `gemini-transcribe-live-1` (`LiveTranscribeWire.kt`) | 1.2 min of audio | $0.0038 a minute in, $0.0026 a minute out | $0.008 |
| Text model | `gemini-3.5-flash-lite` (`CascadeSession.kt`) | 192,000 cached tokens, 28,000 fresh tokens, 1,500 output tokens | $0.03, $0.30, and $2.50 per 1M tokens | $0.018 |
| Text-to-speech | `gemini-3.8-flash-tts`, LEGION's fallback | 1.6 min of audio | $0.022 a call through 2026-12-31, $0.043 from 2027-01-01 | $0.022, then $0.043 |
| Total | | | | $0.047, then $0.069 |

| Users | Speech-to-text | Text model | Text-to-speech, 2027 price | Voice total |
| --- | --- | --- | --- | --- |
| 10 | $0.77 | $1.79 | $4.32 | $6.88 |
| 100 | $7.68 | $17.91 | $43.20 | $68.79 |
| 1,000 | $76.80 | $179.10 | $432.00 | $687.90 |

For comparison, Cartesia `sonic-3.6` in place of Gemini text-to-speech costs $0.046 to $0.078 a call, by plan. On the cheapest plan for each size the voice total is $9.17, $77.71, and $738.10.

### What moves the voice cost

- **Cache misses.** With no cache hits, the text model costs $0.070 a call, not $0.018. At 1,000 users that adds about $520 a month.
- **Explicit cache.** LEGION creates an explicit cache with a 20-minute lifetime (`GeminiStream.kt`). Storage at $1.00 per 1M tokens an hour adds $0.0053 a call. Implicit caching has no storage fee, but Google says it gives no guaranteed savings.
- **A lighter text-to-speech model.** `gemini-3.8-flash-lite-tts` costs $0.014 a call, then $0.029 from 2027-01-01. At 1,000 users that saves about $140 a month at the 2027 price, if its voice is good enough.
- **Older speech-to-text.** Otto moved from `gemini-3.5-transcribe-live` to `gemini-transcribe-live-1` on 2026-12-12. Google calls the old model previous generation. It cost $0.005 and $0.004 a minute, so $0.011 a call.
- **Cartesia concurrency, if Otto ever adds it.** Pro allows 3 text-to-speech requests at once, Startup 5, and Scale 15. LEGION sends one request per sentence. Whether 1,000 users stay under 5 at peak is not measured.

## Backend

Both options run one Rails container and one Postgres database with no standby.

| Item | Lightsail | ECS on Fargate with RDS |
| --- | --- | --- |
| Container | Micro node, 0.25 vCPU and 1 GB: $10.00 | Fargate on ARM, 0.25 vCPU and 1 GB, 730 hours: $8.51 |
| HTTPS endpoint | Included. Lightsail gives each container service a load-balanced TLS endpoint. | Application Load Balancer at $0.0225 an hour: $16.43. About 0.1 LCU at $0.008 an hour: $0.58 (estimate). |
| Public IPv4 | Not priced separately on the Lightsail page. Unverified. | 2 addresses on the load balancer and 1 on the task at $0.005 an hour: $10.95 |
| Postgres | $15 plan with 1 GB memory and 40 GB disk, not encrypted. $30 plan with 2 GB memory and 80 GB disk, encrypted. | `db.t4g.micro` Single-AZ at $0.016 an hour: $11.68. 20 GB gp3 at $0.115 per GB-month: $2.30. |
| Image registry | Images are pushed to the service. No separate charge found. | ECR, 1 GB at $0.10 per GB-month: $0.10 |
| Logs | Container logs are in the Lightsail console. No separate charge found. | CloudWatch Logs. The first 5 GB a month are free, then $0.50 per GB ingested. |
| DNS | Route 53 hosted zone: $0.50 | Route 53 hosted zone: $0.50 |
| Total before S3 | $25.50 with the $15 database, $40.50 with the $30 database | $51.05 |

- Lightsail is about $10 to $25 a month cheaper. The load balancer and its IPv4 addresses are most of the gap.
- The Lightsail Nano node at $7 has 512 MB. A Rails app with Puma likely needs more (guess, not measured), so the table uses Micro.
- The Fargate task gets a public IP so that it can reach ECR, S3, and the vendors. A NAT gateway instead costs about $0.045 an hour, or $33 a month.
- Lightsail includes 500 GB of transfer out each month for the container service. Overage starts at $0.09 per GB.

### S3 for receipts and logbook files

| Users | Stored | PUT requests | GET requests | Transfer out | Cost a month |
| --- | --- | --- | --- | --- | --- |
| 10 | 1.2 GB | 100 | 300 | 0.3 GB | $0.03 |
| 100 | 12 GB | 1,000 | 3,000 | 3 GB | $0.28 |
| 1,000 | 120 GB | 10,000 | 30,000 | 30 GB | $2.82 |

Rates are $0.023 per GB-month for S3 Standard, $0.005 per 1,000 PUT requests, and $0.0004 per 1,000 GET requests. The first 100 GB of transfer out each month is free across AWS, then $0.09 per GB. Phones upload with presigned URLs, so uploads do not pass through Rails.

## Free tiers

- **AWS.** A new customer gets $100 in credits at sign-up and up to $100 more. The Free plan lasts up to 6 months or until the credits run out. It blocks a subset of services. AWS lists Lightsail containers, RDS, and S3 as usable with credits on both plans. A Free plan account closes when the plan ends, so the backend needs the Paid plan before real users. Only new customers qualify. On 2026-12-12 the carwiz account was on the Free plan, with $140 of credits remaining, which expire on 2027-06-12. Credits change, so check the balance again. At the $23.98 a month in [the AWS setup](../aws-setup.md#what-it-costs), $140 lasts about 5.8 months. [The AWS setup](../aws-setup.md#1-find-out-what-account-you-have) says how to check the plan.
- **AWS, conflicting text.** The S3 page says the credits must be used within 12 months. The Free Tier FAQ says 6 months. The RDS page still offers 750 free hours of Single-AZ instances, and the ELB page offers 750 free load balancer hours. Whether those offers apply to a new account under the credit plan is unverified.
- **Gemini API.** All four Gemini models above are free on the free tier. The free tier is marked "Used to improve our products: Yes", and paid use is marked "No". Context caching for `gemini-3.5-flash-lite` is not available on the free tier. Otto stores user transcripts, so the free tier does not fit real users. Free tier rate limits were not checked.
- **Cartesia.** The Free plan has 20,000 credits, about 27 minutes of speech, and 2 text-to-speech requests at once. Commercial use needs a paid plan, from $5 a month.

## Not verified

- Gemini's minimum cache size for `gemini-3.5-flash-lite`. The caching page says 4,096 tokens for Gemini 3 models and does not name Flash-Lite.
- Whether a Lightsail container service or database is charged for public IPv4.
- RDS encryption at rest and backup storage up to the database size at no extra charge. The RDS page text did not include these.
- The LCU use of the load balancer, the Rails memory need, the turn counts, and the characters per call. These are estimates. Replace them with numbers from LEGION's logs or Otto's first calls.
- The Fargate hourly rates. They are derived from the per-second rates in the Fargate page examples.
- The NAT gateway rate in US East (Ohio). It was not checked against the price list files on 2026-12-12. It appears only in the Fargate comparison. Route 53 hosted zones are global, so the Region does not change their price.

## Sources

All read on 2026-12-11. The AWS price list files back the AWS pricing pages. On 2026-12-12 they were read again to compare US East (Ohio) with US East (N. Virginia). The copies read then were published between 2026-12-07 and 2026-12-11. That comparison also read `vpc/USD/current/vpc.json` for public IPv4 and `ecs/USD/current/ecs.json` for Fargate.

- Gemini API pricing: https://aistudio.google.com/docs/pricing
- Gemini context caching: https://aistudio.google.com/docs/caching
- Cartesia pricing: https://cartesia.ai/pricing
- AWS Free Tier: https://aws.amazon.com/free/
- AWS Free Tier FAQ: https://aws.amazon.com/free/free-tier-faqs/
- Lightsail pricing: https://aws.amazon.com/lightsail/pricing/
- Lightsail FAQ: https://aws.amazon.com/lightsail/faq/
- Lightsail container services: https://docs.aws.amazon.com/lightsail/latest/userguide/amazon-lightsail-container-services.html
- Lightsail databases: https://docs.aws.amazon.com/lightsail/latest/userguide/amazon-lightsail-databases.html
- Fargate pricing: https://aws.amazon.com/fargate/pricing/
- Elastic Load Balancing pricing: https://aws.amazon.com/elasticloadbalancing/pricing/
- VPC pricing, for public IPv4 and NAT gateways: https://aws.amazon.com/vpc/pricing/
- RDS for PostgreSQL pricing: https://aws.amazon.com/rds/postgresql/pricing/
- S3 pricing: https://aws.amazon.com/s3/pricing/
- Route 53 pricing: https://aws.amazon.com/route53/pricing/
- CloudWatch pricing: https://aws.amazon.com/cloudwatch/pricing/
- AWS price list files, under `https://b0.p.awsstatic.com/pricing/2.0/meteredUnitMaps/`: `rds/USD/current/rds-postgresql-ondemand.json`, `rds/USD/current/rds-storage.json`, `lightsail/USD/current/lightsail.json`, `elb/USD/current/elb.json`, `s3/USD/current/s3.json`, `datatransfer/USD/current/datatransfer.json`, `route53/USD/current/route53.json`, `cloudwatch/USD/current/cloudwatch.json`, and `ecr/USD/current/ecr.json`
- LEGION vendor choices: `kevinmyo-code/legion` at `d5d0cd8`, files under `app/src/main/java/com/kevin/legion/service/cascade/`
