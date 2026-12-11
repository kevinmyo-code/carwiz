# Use-context profiles

Pick one. It overrides the defaults in SKILL.md where they differ.

## Desktop / web
- Targets 24px min with pointer, 44px on touch breakpoints.
- Body text 16px; minimum 12px for meta text.
- Full motion set allowed; hover states allowed (pointer only).
- Check widths: 400, 768, 1280, 1920.

## Phone app
- Targets 48dp / 44pt; one-thumb reach for primary actions (bottom half).
- Body 16sp; minimum 12sp.
- Respect system font scale up to 200%: nothing clips.
- Check: small phone (360x640dp), large phone, landscape if supported.

## In-car / glance (head units, dashboards, wall displays read in seconds)
- Glance budget: any piece of info readable in **< 2 seconds**, any task done in **≤ 2 taps**.
- Targets **≥ 56dp** (prefer 64-76dp for primary), **≥ 12dp** apart; edges of the screen are easier to hit than the middle.
- Text: primary readouts ≥ 24sp, labels ≥ 14sp, absolute floor 11sp for secondary labels. High weight (500-700).
- Contrast: target **7:1** for anything the driver reads while moving; 4.5:1 is the floor. Verify in both day (sun glare, light wallpaper) and night (no glare, dim screen) themes.
- Night theme: dark ground, no large white areas, accents desaturated enough not to bloom.
- Motion: only feedback motion (press, state change) and ≤ 300ms. No looping decorative animation near primary info; no parallax; nothing that pulls the eye while driving.
- One primary thing per card; no dense lists, no scrolling for anything needed while driving.
- Check every supported resolution (e.g. 1024x600 and 800x480) and every connection state (connected, disconnected, failing, offline).

## Game HUD / game menus
- HUD readable over the brightest and darkest scene content: use outline/shadow or a backing plate, test over both.
- HUD text scales with resolution (reference resolution), never fixed pixels.
- Menus: controller/keyboard focus state as visible as the pressed state; focus order follows layout.
- Motion can be bolder (game feel), but HUD numbers that update every frame don't animate their layout; use tabular digits.
- Check: 16:9, 16:10, 21:9, and the smallest supported window.

## Kiosk / touch display
- Targets ≥ 60px; users stand at arm's length.
- Text ≥ 18px; contrast 7:1 (ambient light).
- Idle/attract state and a clear "start" affordance; time-outs return to start.
