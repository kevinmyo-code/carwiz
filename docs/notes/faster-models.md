# Language models that might answer sooner

Kevin asked on 2026-12-23 for a priced test of faster models against Claude Haiku 4.5, the model that answers Otto's calls. This note holds what the public pages said that day. Nobody has timed any of these models with Otto's own request yet. Read [where a reply's delay goes](reply-delay.md) first.

**No model that a phone can call is clearly faster than Haiku 4.5 on Bedrock.** The best public number, for Qwen3.8 on Cerebras, would save about 0.25 s of a reply that takes about 1.4 s.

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

## The test

Kevin approved this test on 2026-12-23, for up to $0.75. It waits for the two keys that he makes at Anthropic and at Cloudflare.

1. Ask each model the same 20 car questions, inside the same call about a made-up car, and time the first sentence. Haiku 4.5 on Bedrock is the control.
2. Give the 57 [model gates](../../tools/gates/README.md) only to a model whose first sentence comes at least 0.1 s sooner. Run Haiku 4.5 beside it.

A phone can call both of the models that it tries:

- **Haiku 5.5 from Anthropic,** with thinking off. Anthropic's API does not have the limit of 0 tokens that Kevin's Bedrock account has for it. The same key times Haiku 4.5 there too.
- **PhoneLLM Mini Alpha 2 on Cloudflare.** Nobody has published its speed.

Qwen3.8 on Cerebras could join on its free trial. But it needs a server in between, and each call would cost 2.5 times as much as today.

`tools/bench/model_speed/run.py` runs both steps. It signs in to Bedrock with the AWS CLI's `carwiz` login. It reads `ANTHROPIC_API_KEY`, `CLOUDFLARE_ACCOUNT_ID`, and `CLOUDFLARE_API_TOKEN` from `local.properties`, or from the file that `--properties` names, and leaves out a model whose key is missing. [Ask before you run it](../cloud-agents.md#ask-before-any-paid-run).

```
./gradlew :androidApp:dumpGates
python tools/bench/model_speed/run.py --confirm-spend
python tools/bench/model_speed/run.py --confirm-spend --models haiku-5.5-anthropic --answers --cap 0.50
```

To time another model, add it to `tools/bench/model_speed/models.py` and its price to `tools/gates/prices.py`.

## Other ways to start sooner

- **Send only the new messages.** Anthropic's API can [keep a conversation](https://platform.claude.com/docs/en/build-with-claude/message-threads) for about 5 minutes, so each later request leaves out the brief and the tools. That would remove nearly all of the 26 KB that the phone uploads for each request. Bedrock does not have this.
- **Bedrock's own faster mode.** It [covers](https://docs.aws.amazon.com/bedrock/latest/userguide/latency-optimized-inference.html) Claude 3.5 Haiku and no newer Haiku.

## Left out

- **gpt-oss-120b on Groq.** In Pipecat's voice test it started in 98 ms, but 9.3% of its tool calls failed.
- **GPT-5.6 Luna.** In the same test, 11.7% of its tool calls failed.
- **Gemma 4 31B.** Otto used it before Haiku 4.5. On Bedrock it took 566 ms against 474 ms.
