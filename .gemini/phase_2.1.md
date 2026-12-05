Phase 2.1: small fixes only. Make targeted edits to existing files; no rewrites, no refactoring, don't re-read files you don't need to change. Be terse: no running commentary or explanations. Final report max 10 lines.

Fixes

1. Stripes always visible
   - At progress 0 (closed), all 5 stripes are drawn at full alpha in a collapsed state: equal inactive width, on the same fixed diagonal, none expanded.
   - Remove the fade-in/rise-in reveal. Open states (progress 1..5) stay as they are.

2. Gesture zone and travel
   - Replace the center-zone start check: a drag may start anywhere inside the bottom third of the screen (bottomRegionFraction), full width.
   - Add swipeTravelFraction to StripeConfig (default 0.66). The drag distance for the full 0 → 5 range is swipeTravelFraction × bottom region height. Derive progress-per-px from that (replaces dragSensitivity). Dragging further just clamps at 5. This gives slack so the user doesn't need to be precise.
   - Snap, continue-from-open, swipe-up-to-close, and fling behavior are unchanged.

3. Stripe clipping
   - Clip stripes to the full screen rect only, not to a horizontal line at the top of the bottom region. The diagonal bands must continue uninterrupted to the screen edges, with no horizontal cut-off at the top of the stripes.
   - Extend band length beyond the screen bounds so the first and last stripes reach the edges. The last (White) stripe must fully cover the bottom corner it runs into, with no gray gap between it and the screen edge or corner.
   - Keep the anchor/center line fixed.

4. Update the unit tests to match: at progress 0, all alphas are 1, all widths are equal, and none is widest. Vertices must stay inside the screen rect. Keep the other checks.

Verification (minimal)
- Run ./gradlew test
- Install on emulator-5554 only
- Using swipes that start in the bottom third, save exactly 3 screenshots to /home/darkughh/Projects/nue-launcher/validation/phase2_1/: 00_rest.png (closed, no touch), 01_open_green.png, 02_open_white.png. Do NOT analyze the screenshots or take extras.

Final report (only this)
- tests: pass/fail
- the adb swipe command used for green, and the debug overlay line afterward
- files changed
- anything that failed