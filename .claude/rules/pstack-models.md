# pstack model configuration. One line per role. Delete a line to fall back to the skill default.
# `inherit-parent` or `auto` as a value: the role runs on the parent chat model (omit Agent `model`).
# Owner ruling 2026-12-03: subagents on sonnet or opus only, never fable (limits). Fable panel seats -> opus/sonnet; gemini seats -> inherit-parent.
# This file mirrors the owner's user-level rule, because a cloud session does not load user-level rules.
# defaults: 3
# budget: medium (high)
feature, refactoring: opus high
bug-fix: opus high
perf-issue: opus high
hillclimb: opus high
judgment and prose: opus high
arena runners: opus high, sonnet high, inherit-parent
arena cross-judge pool: sonnet high, inherit-parent
swarm workers: sonnet high
interrogate reviewers: opus high, sonnet high, inherit-parent
