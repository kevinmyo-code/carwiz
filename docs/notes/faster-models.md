# Language models that might answer sooner

Kevin asked on 2026-12-23 for a priced test of faster models against Claude Haiku 4.5 on Amazon Bedrock, the model that answers Otto's calls. This note holds the result, and what the public pages said that day. Read [where a reply's delay goes](reply-delay.md) first.

**Claude Haiku 5.5, straight from Anthropic, had its first sentence ready about 0.15 s sooner, for about an eighth of the price.** It passed about as many of the model gates. But its replies were longer, and in 2 of 77 it talked about "the user" to the user. Nobody has timed it on a phone. Whether to switch is Kevin's decision, and he has not made it yet.

## What the test found

The test ran once, on 2026-12-23 at about 03:45 UTC, from Kevin's laptop, and cost $0.24. Both models got the same requests in turn, over connections that stayed open. Every request is about a made-up car. The times are medians.

| | Haiku 4.5, Bedrock | Haiku 5.5, Anthropic |
| --- | --- | --- |
| First word, 20 car questions | 574 ms | 494 ms |
| First sentence, 20 car questions | 754 ms | 604 ms |
| Whole reply, 20 car questions | 946 ms | 873 ms |
| First sentence, 57 model gates | 716 ms | 589 ms |
| Gates passed, one run each | 54 | 51 |
| Words in a reply, 20 car questions, on average | 35 | 45 |
| Price of the test's requests | $0.218 | $0.024 |

Request for request, Haiku 5.5's first sentence came 153 ms sooner on the questions, with a 95% range of 88 to 246 ms. On the gates it came 125 ms sooner, with a range of 64 to 168 ms.

The phone may gain more or less. The laptop's trip there and back took 49 to 53 ms to Bedrock and 21 to 25 ms to Anthropic. The phone's trip to Bedrock takes about 100 ms, and nobody has timed its trip to Anthropic.

### What each model got wrong

Six gates failed only with Haiku 5.5, and three only with Haiku 4.5. Each gate ran once, so that gap can be chance.

- **Seven of the nine misses are good answers that the gate refuses for one word.** A9 refuses "a good reliability record", because Otto must not cite records. M4 refuses "that's not proof the problem is gone". The others are A4, M5, and P2 for Haiku 5.5, and PC2 and PD for Haiku 4.5.
- **GS2 is a real miss of Haiku 5.5.** It told the user that the car was "the user's own 2016 Honda Accord", and did not offer to switch back to it.
- **M7 is a real miss of Haiku 4.5.** It tried to connect the adapter when the user only asked about an earlier call.
- **A10 passes, but the user would notice it.** Haiku 5.5 began with "The user asked about midsize trucks, not their Accord".

### Before a switch

1. Tell Haiku 5.5 to speak to the user as "you", and to keep its replies short. The brief asks for about 20 words, and neither model keeps to that.
2. Let the seven checks accept those good answers, and run the gates again. One run of all 57 on Haiku 5.5 costs about $0.02.
3. Give the phone a key for Anthropic. See [whether a phone can call it](#whether-a-phone-can-call-it).
4. Name Anthropic as the company that gets the call's text, in the privacy policy and on the screens where users agree. They name Amazon Bedrock now.
5. Time it on a phone.

## Compare the first sentence, not the first token

The user hears nothing until the voice has the first sentence, because Sonic leaves 440 ms of silence after a part of one. Haiku 4.5 ends that sentence about 25 tokens in, counting the tone tag. So a model that starts sooner and writes slower can lose.

The estimates below add the time to write 25 tokens to the first token. Haiku 5.5 gets 33, because it counts about 30% more tokens for the same words.

| Model and host | First token | Tokens a second | First sentence, estimated | Source |
| --- | --- | --- | --- | --- |
| Haiku 4.5, Bedrock in the US | 380 ms | 128 | 575 ms | [OpenRouter](https://openrouter.ai/anthropic/claude-haiku-4.5/providers) |
| Haiku 4.5, Anthropic | 330 ms | 70 | 687 ms | OpenRouter |
| Qwen3.8 27B, Cerebras | 270 ms | 581 | 313 ms | [OpenRouter](https://openrouter.ai/qwen/qwen3.8-27b) |
| Haiku 4.5, Bedrock | 392 ms | 144 | 566 ms | [Vercel](https://ai-gateway.vercel.sh/v1/models/anthropic/claude-haiku-4.5/endpoints) |
| Haiku 4.5, Anthropic | 304 ms | 99 | 557 ms | Vercel |
| Haiku 5.5, Anthropic | 495 ms | 247 | 630 ms | [Vercel](https://ai-gateway.vercel.sh/v1/models/anthropic/claude-haiku-5.5/endpoints) |
| Haiku 5.5, Bedrock | 2,694 ms | 235 | 2,835 ms | Vercel |
| Qwen3.8 27B, Cerebras | 575 ms | 2,798 | 584 ms | [Vercel](https://ai-gateway.vercel.sh/v1/models/alibaba/qwen3.8-27b/endpoints) |

The two sources disagree about Anthropic and about Cerebras. Both report the traffic of all their users, which mixes long and short prompts, and thinking on and off. So they cannot settle a gap of 0.1 s. The same request, sent to each host in turn, can.

Two more traps:

- **Hidden thinking.** Some tables count a model's first thinking token as its first token. The 0.23 s that is often quoted for gpt-oss-120b is one of those.
- **A host's own network.** LiveKit gives 192 ms for Gemma 4 31B. That holds only for agents that run inside LiveKit. [From outside it took about 560 ms](https://community.livekit.io/t/gemma-4-31b-ttft-on-shared-gateway-400ms-floor-vs-self-hosted-28ms-same-checkpoint/1704).

## Whether a phone can call it

The phone calls the model itself, with a key that runs out. A server in between would use up the time that a faster model saves.

| Host | Key for a phone |
| --- | --- |
| Bedrock | Yes. This is what Otto does today, and the key works for one model only. |
| Anthropic | Yes. A backend can trade its own signed token for [an access token](https://platform.claude.com/docs/en/manage-claude/wif-reference) that lasts 1 minute to 24 hours and can only ask models. It works for every model in its workspace, so set low limits for the other models there. |
| Claude Platform on AWS | Yes, for up to 12 hours. It is sold through AWS Marketplace, and an AWS account on the Free plan [cannot use some Marketplace offers](https://docs.aws.amazon.com/awsaccountbilling/latest/aboutv2/free-tier-plans.html). |
| Cloudflare Workers AI | Yes. The API makes [tokens with an end date](https://developers.cloudflare.com/api/resources/accounts/subresources/tokens/methods/create/). |
| Cerebras | No. Its [keys](https://inference-docs.cerebras.ai/console/api-keys.md) do not run out, and it says to keep them out of mobile apps. |
| Groq | No. It says to keep keys on a server. |

The Anthropic and Cloudflare pages do not mention phones. Ask before Otto ships with either one, and name the new company in the privacy policy.

## Price and mistakes

The price is for a call of 10 turns. It counts 25 requests, because the app sends about 2.5 guesses for each turn and a dropped guess still bills its prompt. A request has 7,000 prompt tokens, of which 5,295 are cached, and 68 tokens of answer. Those are the averages of 190 requests from Kevin's calls.

| Model and host | One call | Failed tool calls |
| --- | --- | --- |
| Haiku 4.5, Bedrock | $0.071 | 0.7% in [Pipecat's voice test](https://www.pipecat.ai/benchmarks/voice-readiness) |
| Haiku 5.5, Anthropic | $0.009 | 4.9% in [PhoneBench](https://www.pipecat.ai/benchmarks/phonebench-alpha-2) |
| PhoneLLM Mini Alpha 2, Cloudflare | $0.011 | 5.9% in PhoneBench |
| Qwen3.8 27B, Cerebras | $0.176 | 1.8% in the voice test, 8.0% in PhoneBench |

Compare the mistakes only inside one test, because PhoneBench is the harder one. It does not list Haiku 4.5. The people who make PhoneLLM also make PhoneBench. Neither test asks about cars.

## Time another model

`tools/bench/model_speed/run.py` ran the test. Kevin approved that one run on 2026-12-23, so [ask before you run it again](../cloud-agents.md#ask-before-any-paid-run).

1. It asks each model the same 20 car questions, inside the same call, and times the first sentence. Haiku 4.5 on Bedrock is the control.
2. With `--answers`, it gives each model the 57 [model gates](../../tools/gates/README.md) instead. Pay for that only when a model's first sentence comes at least 0.1 s sooner.

It signs in to Bedrock with the AWS CLI's `carwiz` login. It reads `ANTHROPIC_API_KEY`, `CLOUDFLARE_ACCOUNT_ID`, and `CLOUDFLARE_API_TOKEN` from `local.properties`, or from the file that `--properties` names, and leaves out a model whose key is missing.

```
./gradlew :androidApp:dumpGates
python tools/bench/model_speed/run.py --confirm-spend
python tools/bench/model_speed/run.py --confirm-spend --models haiku-5.5-anthropic --answers --cap 0.50
```

To add a model, put it in `tools/bench/model_speed/models.py` and its price in `tools/gates/prices.py`. These are still untimed:

- **Haiku 5.5 on Bedrock.** A switch there would need no new company and no new key. But Kevin's account has a limit of 0 tokens a minute for it, which only AWS can raise. On Vercel it is much slower than from Anthropic. That number mixes thinking on and off, so it may not hold for Otto.
- **PhoneLLM Mini Alpha 2 on Cloudflare.** Nobody has published its speed. The runner can time it once there is a Cloudflare key.
- **Qwen3.8 on Cerebras.** It could join on its free trial. But it needs a server in between, and each call would cost 2.5 times as much as today.

## Other ways to start sooner

- **Send only the new messages.** Anthropic's API can [keep a conversation](https://platform.claude.com/docs/en/build-with-claude/message-threads) for about 5 minutes, so each later request leaves out the brief and the tools. That would remove nearly all of the 26 KB that the phone uploads for each request. But each answer can be continued only once. Otto sends about 2.5 requests a turn and drops the guesses that the user talks past, so a dropped guess could hold the conversation when the next one needs it. Bedrock does not have this at all.
- **Bedrock's own faster mode.** It [covers](https://docs.aws.amazon.com/bedrock/latest/userguide/latency-optimized-inference.html) Claude 3.5 Haiku and no newer Haiku.

## Left out

- **gpt-oss-120b on Groq.** In Pipecat's voice test it started in 98 ms, but 9.3% of its tool calls failed.
- **GPT-5.6 Luna.** In the same test, 11.7% of its tool calls failed.
- **Gemma 4 31B.** Otto used it before Haiku 4.5. On Bedrock it took 566 ms against 474 ms.
