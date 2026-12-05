Phase 1 (skeleton launcher) is done and working. This is phase 2: the swipe gesture and stripe visuals, using fake data. Do ONLY what's listed here. No real app contents inside folders, no textures, no persistence, no customization UI. Solid colors only.

Concept (context only)
The home screen is solid gray and looks empty. The user touches near the center of the screen and drags down. Diagonal color stripes appear across the bottom third of the screen, hidden until the drag starts. As the user drags down, the stripes open one at a time, in this order: Red, Orange, Green, Blue, White. Releasing leaves one open. Swiping up closes everything.

Requirements

1. Single source of truth
   - ONE state value drives all visuals: a continuous drag progress from 0f (closed) to 5f (last stripe fully reached). The integer part is the active stripe index; the fraction is progress toward the next. Derive every size, position, and alpha from this value. Do not keep separate animation states per stripe.
   - Put the geometry in one pure, side-effect-free function: computeStripeGeometry(progress: Float, canvasWidth: Float, canvasHeight: Float, config: StripeConfig): StripeGeometry. It returns, per stripe, the polygon vertices (as fractions-converted-to-pixels), width, and alpha. No Compose or Android dependencies, so it can be unit tested.
   - Put all tunables in one StripeConfig data class with defaults, in one file: stripeCount (5), bottomRegionFraction (1/3), diagonalAngleDegrees, activeWidthRatio (active stripe width relative to inactive), dragSensitivity, snapDurationMs, centerZoneWidthFraction (0.5), centerZoneHeightFraction (0.4), swipeUpThresholdDp, minDragSlopDp. No hardcoded pixel values anywhere else. Use fractions of canvas size.

2. Stripes (Compose Canvas, no bitmaps)
   - Default colors, top to bottom: Red #E53935, Orange #FB8C00, Green #43A047, Blue #1E88E5, White #F5F5F5
   - Stripes are parallel diagonal bands arranged along a fixed diagonal across the bottom third of the screen, clipped to that region so they form triangular and trapezoid shapes
   - The diagonal's center line and anchor never move
   - At progress 0 nothing is visible. Stripes fade and slide in as the drag begins (a tunable early range of progress, for example 0 to 0.3)
   - The active stripe is noticeably wider than the others. As progress moves between stripes, the next one grows to full width while the previous shrinks back, with smooth interpolation and no hard jumps
   - Panels rise from the bottom edge of the screen

3. Gesture
   - A drag only starts if the touch begins inside the central zone (centerZoneWidthFraction by centerZoneHeightFraction, centered). Touches outside it do nothing.
   - Drag down increases progress, scaled by dragSensitivity
   - On release, animate to the nearest whole stripe with an ease-out animation of snapDurationMs. That stripe stays open.
   - From an open state, a new drag down continues from the current stripe
   - A swipe up from any open state animates progress back to 0, closing everything
   - Clamp progress to 0..5. The last stripe (White) will become the app tray later, but for now it is just a white stripe like the others.
   - Use pointerInput with detectVerticalDragGestures or an equivalent. Track velocity, and treat a fast fling in either direction sensibly (a down fling advances one stripe at least, an up fling closes).

4. Open state
   - When a stripe is open and released, its color fills a triangular panel covering that stripe's section of the bottom third, with its name (Red, Orange, Green, Blue, White) as plain centered text. Use dark text on White and light text on the others.

5. Keep working
   - Back button still does nothing
   - Home press resets to the closed state
   - The long-press debug app list from phase 1 must keep working and must not conflict with the drag gesture. It gets removed in a later phase.

6. Debug overlay (temporary, toggleable)
   - Add a small debug text overlay in the top-left corner, shown only when the debug list is not showing, that displays: current progress value (2 decimals), active stripe index, gesture state (Closed / Dragging / Snapping / Open), and canvas size in px. Gate it behind a single DEBUG_OVERLAY boolean constant. This helps me validate behavior from screenshots.

Testing (Pixel 8 Pro emulator ONLY, emulator-5554. Always target the serial explicitly.)
   - Write a plain JVM unit test for computeStripeGeometry that checks: at progress 0 all alphas are 0; at progress = 0, 1, 2, 3, 4 exactly one stripe is the widest; widths and alphas are continuous (no jump greater than a small epsilon) when progress is swept in 0.05 steps from 0 to 5; the diagonal anchor point is identical across all progress values; all vertices stay inside the bottom region. Run it with ./gradlew test and include the result.
   - On the emulator, use adb `input swipe` starting inside the center zone to test: a short partial drag with release, a drag long enough to reach each of the 5 stripes, a continue-from-open drag, a swipe up to close, a swipe starting OUTSIDE the center zone (must do nothing), and the long-press debug list still working.
   - Save screenshots to /home/darkughh/Projects/nue-launcher/validation/phase2/ with descriptive names: 00_closed.png, 01_mid_drag.png, 02_red_open.png, 03_orange_open.png, 04_green_open.png, 05_blue_open.png, 06_white_open.png, 07_after_swipe_up.png, 08_outside_zone_swipe.png. Keep the debug overlay visible in them.

Final report must include (I validate from this text, so be specific):
   a. The full contents of the StripeConfig file with the default values you chose
   b. A table of computeStripeGeometry output at progress = 0, 0.5, 1.0, 1.5, 2.0, 3.0, 4.0, 5.0 for the Pixel 8 Pro canvas size: per stripe, width and alpha (just the numbers)
   c. The polygon vertices of the active stripe at progress = 2.0
   d. The unit test results
   e. For each adb swipe you ran: the exact command, and the progress value and gesture state shown in the debug overlay afterward
   f. Any assumptions about geometry you made, since the spec is intentionally loose on exact stripe shapes (angle, widths, how the panel triangle is derived)
   g. Anything that did not work or that you were unsure about
   h. The list of files created or changed

Acceptance criteria
- Closed state is identical to phase 1 (solid gray, nothing visible)
- Drag down from the center reveals stripes; the active one is widest; neighbors resize smoothly
- Releasing between stripes snaps to the nearest; that stripe stays open as a labeled triangular color panel
- Dragging down again continues; swiping up closes all
- Swipes starting outside the center zone do nothing
- Unit tests pass