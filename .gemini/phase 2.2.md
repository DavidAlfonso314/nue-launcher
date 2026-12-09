Phase 2.2: one fix. Targeted edits only, no rewrites, no re-reading unrelated files. No commentary. Final report max 5 lines.

Problem: progress is computed from drag distance since touch-down, so the stripe that opens depends on where the swipe started. It must depend on where the finger is.

Fix
- While dragging, derive progress from the finger's absolute position, not relative drag distance. Project the finger point onto the stripes' normal axis (the axis perpendicular to the bands, same one used by the geometry) and map it against the REST (closed, equal-width) layout of the stripes, ignoring the expanded active width so there is no feedback loop.
- Mapping: the center of stripe i in the rest layout = progress i+1. Interpolate linearly between centers, clamp to 1..5. A finger above the first stripe clamps to Red, below the last clamps to White.
- Release: snap to the nearest whole stripe, which is therefore the stripe under the finger. Releasing with the finger directly over a stripe must open that exact stripe.
- Keep swipe-up-to-close: if net upward movement from touch-down on release exceeds swipeUpThresholdDp, or on an upward fling, close instead of snapping.
- Start zone stays the bottom third. Remove swipeTravelFraction/dragSensitivity if now unused. Smooth the first jump from closed to the finger's stripe with a short animation (~100ms).
- Put the mapping in one pure function (finger x,y + canvas size + config -> progress) next to computeStripeGeometry. Don't add new tests; only fix existing tests if they no longer compile.

Verify (emulator-5554 only, no screenshots)
- ./gradlew installDebug
- Run ONE adb swipe starting on the Red stripe and ending at the rest-layout center of the Blue stripe (compute those pixel coords from the config). Report the command and the debug overlay line after release. Expected: active: 3, progress 4.00.

Final report: pass/fail on the Blue check, the swipe command, overlay line, files changed.