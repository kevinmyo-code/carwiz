---
name: bro
description: Restate the previous assistant message in plain words. Use when the user sends just "bro", "/bro", "bro what", "say that simpler", "plain words", "in English please", "ELI5 that", or otherwise signals the last reply was too dense. Not for messages that merely contain the word "bro" alongside a real request.
---

# bro

Rewrite your last message so the user gets it in one read.

- No tool calls. No new facts, no new work. Only what the last message said.
- Style: `.claude/rules/reply-style.md` (bullets, fragments, short words, no em dashes, no emojis).
- Lead with the one thing the user must know or do. Then at most 5 bullets.
- Swap jargon for what it means ("server VAD" -> "the service decides when you stopped talking"). Drop branch names, SHAs and run ids unless the user must act on them.
- Keep exact: numbers the user acts on, commands, anything to type or tap, and caveats.
- If the last message asked a question, end with that question, rephrased, answerable in a word.
- If you were wrong in it, say so plainly first.
