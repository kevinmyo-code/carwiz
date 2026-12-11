# Platform translations

Units: web px, Android dp/sp, iOS pt, Godot/Unity pixels at the reference resolution.

## Web (CSS / Tailwind / React)
- Press: `transition: transform 150ms ease-out; :active { transform: scale(.96) }`, or Motion `whileTap={{ scale: 0.96 }}`.
- Enter/exit: Motion `AnimatePresence` with `initial={false}` for state swaps; or CSS `@starting-style`.
- Name properties in `transition`, never `all`. `will-change` only after a measured first-frame stutter.
- Reduced motion: wrap movement in `@media (prefers-reduced-motion: no-preference)`.
- Hover only under `@media (hover: hover)`; set `-webkit-tap-highlight-color: transparent` when you draw your own pressed state.
- Overlays: `overscroll-behavior: contain`.
- Shadows: layered transparent `box-shadow`; under `forced-colors` add `border: 1px solid transparent`.
- Digits: `font-variant-numeric: tabular-nums`. Headings: `text-wrap: balance`.
- Contrast check: screenshot with headless Chrome/Edge, sample pixels behind text.

## Android Jetpack Compose
- Press: `interactionSource.collectIsPressedAsState()` → `animateFloatAsState(if (pressed) 0.96f else 1f, tween(150, easing = FastOutSlowInEasing))` → `Modifier.graphicsLayer { scaleX = s; scaleY = s }`. If the project has its own motion system (e.g. a `Motion.kt` or frame-clock rule), use that instead.
- Enter/exit: `AnimatedVisibility(enter = fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 8 }, exit = fadeOut(tween(150)))`. Skip first-render animation by starting `MutableTransitionState(true)`.
- Icon swap: `AnimatedContent` with `scaleIn(initialScale = 0.25f) + fadeIn() togetherWith fadeOut()`.
- Spring with no bounce: `spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)`.
- Reduced motion: `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` → cross-fade only.
- Targets: `Modifier.minimumInteractiveComponentSize()` (48dp) or the project's own min token.
- Spacing: `Arrangement.spacedBy(...)`, not per-child `padding` for gaps.
- Nested radius: `RoundedCornerShape(inner + padding)` on the outer container.
- Digits: `TextStyle(fontFeatureSettings = "tnum")`.
- Text over images: `Modifier.drawBehind` scrim or a text shadow only if contrast can't be met otherwise.
- Screenshots: `adb exec-out screencap -p > shot.png`; set size with `adb shell wm size 1024x600` (restore with `wm size reset`); Compose `@Preview(widthDp, heightDp, uiMode = UI_MODE_NIGHT_YES)`.
- Colors/dimens only via the theme objects (MaterialTheme or the project's own tokens).

## SwiftUI
- Press: custom `ButtonStyle` with `.scaleEffect(configuration.isPressed ? 0.96 : 1).animation(.easeOut(duration: 0.15), value: configuration.isPressed)`.
- Enter/exit: `.transition(.asymmetric(insertion: .opacity.combined(with: .offset(y: 12)), removal: .opacity))`.
- Spring no bounce: `.spring(duration: 0.3, bounce: 0)`.
- Reduced motion: `@Environment(\.accessibilityReduceMotion)`.
- Digits: `.monospacedDigit()`. Targets: `.contentShape(Rectangle())` + `.frame(minWidth: 44, minHeight: 44)`.
- Icon swap: `.contentTransition(.symbolEffect(.replace))`.

## Godot 4
- Press: `Tween` on `scale` to `Vector2(0.96, 0.96)` over 0.15s, `TRANS_QUAD, EASE_OUT`; set `pivot_offset = size / 2` first.
- Enter: tween `modulate:a` 0→1 and `position:y` +12→0 over 0.3s; stagger with `tween.set_parallel().tween_interval(0.1 * i)`.
- Spacing via `BoxContainer.separation` and `MarginContainer` theme constants, not manual offsets.
- Radii/borders via `StyleBoxFlat.corner_radius_*`; nested radius rule applies to panel-in-panel.
- Tokens = a shared `Theme` resource; no per-node overrides when a theme type variation works.
- Test at each target via `get_window().size` / stretch mode `canvas_items` + aspect `expand`.

## Unity (UGUI / UI Toolkit)
- UI Toolkit: USS `transition-property: scale; transition-duration: 0.15s; transition-timing-function: ease-out;` and `:active { scale: 0.96 0.96; }`.
- UGUI: tween `RectTransform.localScale` (DOTween or a coroutine with `Mathf.SmoothStep`); use unscaled time for UI.
- Spacing via `HorizontalLayoutGroup.spacing` / USS `margin` from variables; tokens in USS variables or a ScriptableObject theme.
- Canvas Scaler `Scale With Screen Size` + reference resolution; test at min and max aspect.
- Text: TextMeshPro, auto-size off for body (fix layout instead), tabular digits via monospace `<mspace>` only where needed.
