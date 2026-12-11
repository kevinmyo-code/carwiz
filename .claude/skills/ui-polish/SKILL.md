---
name: ui-polish
description: Audit and polish a UI with exact values for contrast, spacing, radii, touch targets, motion and icon states, on any platform (web, Android Compose, SwiftUI, Godot, Unity). Use when the user says /ui-polish, asks to make a screen look better, review UI, fix readability, add polish or animation, or after building a new screen. Respects the project's existing design tokens.
---

# UI polish

A design-engineering pass with fixed numbers instead of taste. Works on any UI stack. Two modes:

- **Audit** (default): find problems, rank them, show evidence. Change nothing until the user picks.
- **Fix**: user said "fix", "polish it", or picked findings. Apply, rebuild, re-check.

## 1. Orient first (always)

1. **Platform.** Detect from the repo: web (CSS/Tailwind/React), Android Compose, SwiftUI, Godot, Unity UI. Then read `platforms.md` for that stack's translation of every rule below.
2. **Use context.** Pick one profile from `contexts.md`: desktop/web, phone, in-car/glance, game HUD, kiosk. It overrides the defaults below (e.g. in-car raises target sizes and cuts motion).
3. **Existing system.** Find tokens/theme files (CLAUDE.md, theme/, tokens, tailwind config, `*Colors`, `*Dimens`, `Motion`). Project rules beat this skill. Never introduce raw values where a token system exists; add a token instead.
4. **Scope.** The screens or components named, or the current diff. Don't audit the whole app unless asked.

## 2. Look at it for real

Rules checked only in code miss the worst bugs (text over a photo, clipping at a small size). Get pixels:

- Web: headless browser screenshots at each breakpoint, light and dark.
- Android: emulator/device `adb exec-out screencap -p` at each target resolution, or Compose preview screenshots. Day and night.
- Godot/Unity: run the scene and capture, or render the UI scene at target resolutions.
- Capture every **state**, not just the happy one: empty, loading, error, disconnected, long text, max items, disabled, pressed/active.

If screenshots are impossible, say so in the report and mark visual findings as "from code, unverified".

## 3. The rules

### Contrast and color
- Body text ≥ 4.5:1, large text (≥ 18pt / 24px / 24sp, or 14pt bold) ≥ 3:1, icons and control edges ≥ 3:1.
- Measure against the **actual pixels behind the text** (wallpaper, photo, gradient), worst-case region, not the theme background value.
- Accent colors are for fills, rings, bars. Text in an accent color must pass the same 4.5:1; if not, use the text color and keep the accent on a non-text element.
- Color is never the only cue for state (on/off, error). Pair with shape, fill, icon or label.
- Every color defined once as a token per theme. Check both themes with the same rigor; dark is not an inversion.
- Neutrals carry a slight hue toward the accent, not pure mid-grey.

### Spacing and layout
- One spacing scale (4 or 8 base). Every gap is on it.
- Gaps between siblings come from the container (gap/Arrangement.spacedBy/separation), not per-item margins.
- Related things closer together than unrelated things (inner gap < outer gap).
- Repeated items share edges, baselines, inner padding; recurring elements sit in the same spot on each.
- Nothing clips or overlaps at the smallest supported size. Long text wraps, truncates with ellipsis on purpose, or scales down, never cut mid-glyph.
- Tabular/aligned digits for numbers that update or sit in columns (clocks, speeds, prices).

### Surfaces and radii
- Nested corners: **outer radius = inner radius + padding** (+ border width). Past ~24 padding, or asymmetric padding, give each layer its own token instead.
- Optical alignment: icons and play triangles look off-center when centered mathematically. Nudge ~2 units; give the icon side of a button ~2 less padding.
- Depth by role: only the element that must stand apart gets fill + border + shadow. Same card chrome on everything flattens hierarchy.
- Dividers, table cells, selected states and inputs keep borders; floating surfaces get soft layered shadows (or tonal elevation on Material).
- Images on similar-color backgrounds get a hairline outline: 1 unit, black at 10% (light) / white at 10% (dark).

### Touch and hit areas
- Minimum target: 44pt (iOS), 48dp (Android), 44px (web touch), larger per context profile. Visual can be smaller; the hit area cannot.
- ≥ 8 between adjacent targets.
- Pressed state on every tappable thing. Disabled things show disabled and never animate on press.

### Motion
- Press: scale to **0.96 over 150ms, ease-out**. Release reverses from wherever it is (spring/transition, not keyframes).
- Enter: opacity 0→1 + rise **12 units over 300ms, ease-out**; stagger sibling chunks **100ms**. Optional 4-unit blur where cheap.
- Exit: faster than enter, **150ms**, ease-out, opacity + slight drop. Slide fully away only when the direction means something (back, dismiss).
- High-frequency interactions (typing, tab switches, list hover, keys pressed many times): no animation, or ≤ 150ms fade/color only.
- Icon swap (play↔pause, like): scale 0.25→1 + opacity 0→1, 300ms, curve `cubic-bezier(0.2, 0, 0, 1)` or a critically damped spring (no bounce).
- First render: state swaps don't animate on initial load; only deliberate entrances do.
- Theme switch: suppress transitions for that frame so everything doesn't animate at once.
- Animate only transform and opacity (and color) where possible; never layout-thrashing properties per frame.
- Respect the platform's reduce-motion setting: replace movement/scale/blur with a plain cross-fade.
- Enter and exit use different curves and durations on purpose; never one shared default.

### Icons
- One icon family per app. Outline = default, filled = active/selected.
- Stroke scales with text weight: ~1.5 at regular to ~2.5 at bold.
- Icon color inherits the text color of its control; state changes swap fill, not hue alone.
- Icon size steps match the type scale (e.g. 16/20/24/32), centered optically.
- Directional icons mirror in RTL; clocks, media play, checkmarks don't.

### Typography
- One type scale, ≤ 6 sizes in use. Headings balanced; body ~45-75 characters wide.
- Uppercase labels get +0.04-0.08em tracking. Don't track lowercase body.
- Line height ~1.4-1.6 for body, ~1.1-1.25 for display.
- Minimum readable size per context profile. Never shrink text to make it fit; fix the layout.

### Copy
- Labels are verbs or nouns the user would say ("Play", "Connect Spotify"), not system terms.
- Errors say what happened and what to do, in one line. Empty states say how to fill them.
- Same thing, same word, everywhere.

## 4. Report

Ranked table, worst first. Severity: **P0** unreadable/unusable/broken, **P1** clearly wrong or inconsistent, **P2** polish.

| # | Sev | Where (file:line or screen) | Problem | Rule | Fix (exact value/token) |
|---|-----|-----------------------------|---------|------|-------------------------|

- Each finding names the exact new value or token, not "increase contrast".
- Attach or reference the screenshot that shows it, with the measured value (e.g. "2.1:1 on wallpaper sky region").
- End with: count by severity, what was not checked and why.
- Keep the user's communication style (short, no filler).

## 5. Fix mode

- Change tokens first, components second. One token edit that fixes ten findings beats ten local overrides.
- Keep the project's density and look; this is polish, not a redesign.
- Rebuild, re-screenshot the same states, re-measure. Report before/after numbers for each fixed finding.
- Follow the repo's own build/test/commit rules (CLAUDE.md).
