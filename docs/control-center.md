# Control center

Kevin asked on 2026-12-19 for one dashboard that shows the health of the business and the cost of every vendor. He chose a live page on the backend over the claude.ai cost artifact. The page is `GET /admin` on the backend. It asks for the admin key, `FEEDBACK_READ_KEY`, once and keeps it in the browser.

## What it shows

| Section | Source | Fresh |
| --- | --- | --- |
| How often Otto is right: his first guess and his top three, by car, by problem, and by version of Otto, how many results are left out by grade, and how many cases wait | `GET /admin/metrics`, from the diagnosis cases that phones send under **Help improve Otto** | Every minute |
| Repair data: how many cases the server holds, by grade, how many wait for a result, how many have engine readings from before and after the repair, and how many allow each use | `GET /admin/metrics`, from the same cases | Every minute |
| Open cases: each case that waits for a repair or its proof, with its grade | `GET /admin/open_cases`, from the same cases | Once, when the page opens |
| Wrong guesses: each first guess that a repair proved wrong, what the repair was, the version of Otto that guessed, and a button that opens the text of the call | `GET /admin/wrong_guesses`, from the same cases, and `GET /call_transcripts/<id>` for a call | Once, when the page opens |
| Tester requests: who asked on the website to join the test, with a button that deletes one and a button that copies the Android emails for Play Console | `GET /admin/tester_requests` | Once, when the page opens |
| Bills this month: Cartesia credits and their price, AWS usage by service | `GET /admin/bills`, which asks Cartesia and AWS Cost Explorer | Cartesia every 10 minutes, AWS every 6 hours |
| Anthropic, for calls and consults | A link to the cost page of the Claude Console. The tile says "not set up", because [the cost API](https://platform.claude.com/docs/en/manage-claude/usage-cost-analytics-api) needs an Admin API key, and the backend has none. The estimated cost below counts Anthropic's part. | Not read |
| Gemini | A link to the AI Studio spend page. Google has no spend API for AI Studio. | Not read |
| Users, calls, talk minutes, consults, estimated cost per day and per user, caps hit, feedback, diagnostic log batches today | `GET /admin/metrics`, from the backend's own tables | Every minute |
| [App check](app-check.md): which platforms are set up, the switch, how many active phones passed, how many look like robots, and the commonest reasons why phones did not pass | `GET /admin/metrics` | Every minute |
| Who opened the data: how often each kind of data was opened with the admin key in the last 30 days, how many rows that showed, and when it was last opened | `GET /admin/metrics` | Every minute |
| Revenue, estimated cost, and estimated profit this month. Revenue reads "not charging yet" until Otto charges. | `GET /admin/metrics` | Every minute |

"7 of 9" means that 9 repairs settled whether Otto's first guess was right, and that it was right 7 times. Only gold and silver results count. [The grades](../backend/README.md#the-grades) say how well a result is proven. The page says "Too few to quote yet" until 30 are settled. [The scoring rule](../backend/README.md#the-scoring-rule) says which cases count.

Repair data counts every case. The scores above it count only the cases that allow scoring, so the two can differ. A case allows what the privacy policy said when the phone sent it. A use that the policy has never named stays at 0 until the policy has new wording. See [what a case may be used for](../backend/README.md#what-a-case-may-be-used-for).

An open case waits for something. Its state says what.

| State | What it waits for |
| --- | --- |
| No repair logged yet | The driver has not logged a repair for the diagnosis. |
| Repaired, waiting for proof | A repair is logged, and neither a scan nor the driver has said whether it worked. |
| Driver says fixed, waiting for a scan | The driver says that it worked, and no scan has proved it yet. |

A case leaves the list 90 days after the phone last sent it. The page shows the car's year, make, and model, and never whose car it is.

**Read call** in Wrong guesses opens what the driver and Otto said, what Otto read with his tools, and the driver's rating. **No text** means that the case has no link to a call. Otto did not send the call, its text was deleted, or the app was too old to say which call it was. The link can also be missing because the case came before the call's text, until the phone sends the case again, or because another install sent the case last, such as after a reinstall. A case is on the list only if a phone first sent it on December 24, 2026 (UTC) or later, because the privacy policy did not name this use before. To test a new version of Otto on one of these calls, [start from a wrong guess](../tools/evals/README.md#start-from-a-wrong-guess).

Open cases, Wrong guesses, and Tester requests hold people's data, and the server records each time that somebody opens them. So they load once, when the page opens or after a sign-in, and not every minute. Reload the page to see new ones.

Who opened the data counts the openings. It cannot say who it was, because everybody uses the same key, and it does not see somebody who connects to the database itself. See [who opened the data](../backend/README.md#who-opened-the-data).

Google Play tries each new build on machines of its own, and each one looks like a new user. The page calls them robots. It leaves them out of the diagnoses, the repair data, the user counts, and the charts, and counts them under **Robots**. This month's cost and profit still count them, because their calls were paid for. [Robots](../backend/README.md#robots) says how the backend tells them from people, and [the app check guide](app-check.md#check-that-it-records) explains **Robots, active 7d**.

A vendor without its key shows as not set up. A vendor that refuses or does not answer shows as unavailable with the reason, never as $0. The backend tables and the endpoints are described in [the backend readme](../backend/README.md#the-business-dashboard).

AWS usage is the cost before credits and refunds, because the request to Cost Explorer leaves both out. On the Free plan the credits cover it, so the bill stays at $0 until the credits run out.

## Spend ceilings

| Vendor | Ceiling | Set |
| --- | --- | --- |
| Gemini, AI Studio project Otto | $35 a month, a hard stop that resets on the 1st | Kevin's pick, set in AI Studio on 2026-12-19 |
| Anthropic | Each workspace, [one for calls](direct-voice.md#claude-haiku-55-on-anthropic) and [one for consults](direct-voice.md#the-deeper-look-on-anthropic), stops at its own monthly limit | In the Console, under [spend limits](https://platform.claude.com/spending/spend-limits). The amounts are not recorded here. |
| Cartesia | Overages are off, so calls stop at the plan's credits | Read on 2026-12-19 |
| AWS | The Free plan charges nothing past its credits | Read on 2026-12-19 |
| Each install | $3 of estimated spend a month | [The monthly spend cap](../backend/README.md#the-monthly-spend-cap) |

## Set it up

Kevin does these once, from the laptop.

1. Make a Cartesia admin key at https://play.cartesia.ai/keys/admin, then store it without showing it:

	```sh
	gh secret set CARTESIA_ADMIN_API_KEY --repo kevinmyo-code/carwiz
	```

2. Deploy the cost reader stack. It makes the IAM user `otto-cost-reader`, which may only call `ce:GetCostAndUsage`.

	```sh
	aws cloudformation deploy --profile carwiz --region us-east-2 \
	  --stack-name otto-cost-reader --template-file infra/cost-reader.yaml \
	  --capabilities CAPABILITY_NAMED_IAM
	```

3. Copy its access key into GitHub secrets. The values go from AWS to GitHub through a pipe and are never shown.

	```sh
	secret=$(aws secretsmanager get-secret-value --profile carwiz --region us-east-2 --secret-id otto/cost-reader --query SecretString --output text)
	echo "$secret" | jq -r .AWS_COST_ACCESS_KEY_ID | gh secret set AWS_COST_ACCESS_KEY_ID --repo kevinmyo-code/carwiz
	echo "$secret" | jq -r .AWS_COST_SECRET_ACCESS_KEY | gh secret set AWS_COST_SECRET_ACCESS_KEY --repo kevinmyo-code/carwiz
	unset secret
	```

4. Run **Deploy backend**.

## What it costs

Cost Explorer charges $0.01 for each request. The backend keeps an answer for 6 hours, so it asks at most 4 times a day, about $1.20 a month, plus one request after each deploy. The Cartesia usage API and the backend's own tables cost nothing.
