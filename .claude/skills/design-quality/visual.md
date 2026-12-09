# Visual design and motion

Rules for layout, type, color, dark mode and motion. (rN) is rule N in `docs/research/ui-quality.md` section 9.

## Layout and spacing

- Take every spacing, radius and size from `packages/design-tokens`. Spacing steps are multiples of 4; layout and component spacing uses multiples of 8. A literal number in a style is a missing token: add the token or use an existing one (r1).
- Give each screen one primary focus, placed first. Group secondary items and make them quieter through size, weight or color (r2).
- Keep content and controls inside the safe area on every device size (r3).
- Leave about 12 pt between a bezeled control and its neighbors, about 24 pt around controls without a bezel (r4).
- Render covers in one fixed 2:3 frame with a designed placeholder for missing covers. Covers, not decoration, carry list rows and detail headers (r5).
- Vary rhythm on purpose: a large cover, then tight metadata; a dense list, then an open section. Sections that all share one size and gap read as templated (r6).
- Choose corner radius and shadow per component role, from tokens (§7 counter-moves).

## Typography

- Two families: the serif for titles, the sans for UI and body. One family per paragraph (r7).
- Sizes come from the named scale in tokens. Body text is at least 16 sp on Android and 17 pt on iOS; nothing goes below 11 pt (r8).
- Body line height is 120–145% of the size. Reading text on the web runs 45–90 characters per line (r9).
- All text scales with the system setting: `maxFontSizeMultiplier` is 2 or higher, and content text keeps `allowFontScaling` on (r10).
- At 200% text size nothing clips or overlaps; horizontal rows reflow into stacked layouts (r11).
- Thin and ultralight weights appear only at display sizes (r12).
- Show hierarchy with weight, size and color, and keep it intact when text grows; meaningful icons grow with the text (§1).

## Color

- One accent. It marks the primary action and selection, and means the same thing on every screen (r14).
- Text pairs reach 4.5:1, or 3:1 at 18 pt (14 pt bold) and above, in light and in dark mode. Control boundaries, focus and state indicators and meaningful icons reach 3:1 against their neighbors. 4.49:1 fails (r15).
- Use color by role token (background, surface, text, accent, error), never by hex value in a component (r14, r16).
- Light mode uses paper off-white for the background and ink for text, not pure white and pure black (r20).
- Fills are flat. Accent, buttons, headlines and backgrounds carry a single color (r21).
- Pair every color-coded state with an icon or text: errors carry an icon and a message, selection carries a shape change or check (r19).

## Dark mode

- Follow the system appearance; there is no in-app theme switch (§2, v1 scope).
- Each color token has its own dark value: dimmer surfaces, a lighter and less saturated accent, never the inverted or identical hex (r16).
- Show elevation with lighter surfaces, not shadows (r17).
- Dim cover images slightly in dark mode so white covers do not glow (r18).
- Check contrast again in dark mode; a pair that passes in light mode proves nothing about dark (r15).

## Motion

- Every animation has a stated purpose: feedback, orientation or continuity. Motion without one comes out (r22).
- Durations come from tokens: about 100 ms for feedback, 200–300 ms for sheets and screen changes, 400 ms at most in normal UI. Exits are shorter than entrances (r23).
- Entering motion decelerates, exiting motion accelerates; movement is never linear (r24). Material's standard curves are listed in §3.
- Position springs may bounce slightly; opacity and color springs settle without overshoot (r25).
- With reduced motion on, every movement becomes a fade or an instant change. Read the setting at runtime and listen for changes (`AccessibilityInfo` `reduceMotionChanged`); Reanimated's `useReducedMotion` alone reads it only at launch (r26, §3).
- Input works during every animation; the user can act or cancel mid-motion (r27).
- Frequent interactions (tab switches, list taps) use the platform's motion and nothing more (r28).
- Skeleton shimmer stops under reduced motion (r29).
- Error text appears in place without animation (§3).
