# UI quality research

Reference for the `design-quality` skill (ADR-0020, issue #69). It collects guidance for the Dogear app (Expo, iOS and Android), the Astro companion website, and the store listings. The visual direction is "warm and bookish": paper off-white and ink, one accent color, serif titles, a sans for the interface, book covers leading the layout. The UI is in English and German.

Every claim carries a source number from [Sources](#sources). Sources marked **(secondary)** are designer write-ups, blog posts, news articles or community guides. They are used only where no primary source exists, mostly in the section on AI tells. A sentence marked **(editorial)** is a judgement made for Dogear with no external source behind it.

Research date: 2026-12-09.

## Contents

1. [Layout, spacing, hierarchy and typography](#1-layout-spacing-hierarchy-and-typography)
2. [Color](#2-color)
3. [Motion](#3-motion)
4. [Interaction and UX](#4-interaction-and-ux)
5. [Accessibility baseline and how to verify it](#5-accessibility-baseline-and-how-to-verify-it)
6. [Interface copy in English and German](#6-interface-copy-in-english-and-german)
7. [AI tells in visual design and copy](#7-ai-tells-in-visual-design-and-copy)
8. [Store listings and the landing page](#8-store-listings-and-the-landing-page)
9. [Rules](#9-rules)
10. [Sources](#sources)

---

## 1. Layout, spacing, hierarchy and typography

### Layout and hierarchy

- Order content by relative importance, align elements so they are easy to scan, use indentation to show hierarchy, and group related items [12].
- Use progressive disclosure to keep layouts clean, and make controls look different from content [12].
- Design layouts that adapt to text-size changes, and preview on several devices, localizations and text sizes [12].
- Respect the safe area: content must not sit under the camera housing, status bar, tab bar or home indicator [12].
- "Aesthetic and minimalist design" is one of Nielsen's ten heuristics: every extra unit of information competes with the relevant ones [N1].
- Consistency and standards: follow platform conventions so people do not wonder whether different words or actions mean the same thing [N1].

### Spacing system

- Android UI uses an 8 dp grid for layout, components and spacing; smaller elements such as icons and type align to a 4 dp grid. "If using a baseline grid, stick to measurements of 4 and 8" [26].
- Specify layout in dp and type in sp so user font settings are respected [26].
- Apple suggests about 12 pt of padding around elements that have a bezel and about 24 pt around the visible edges of elements without one, so people do not tap the wrong control [7].
- Recommended aspect ratios for images and surfaces include 2:3 and 3:4 [26]. Book covers are close to 2:3, so a fixed 2:3 cover frame fits the system **(editorial)**.

### Type scale

- Apple's default body size on iOS is 17 pt and the minimum is 11 pt [7].
- Material 3's baseline scale: Display 57/45/36 sp, Headline 32/28/24 sp, Body 16/14/12 sp (plus Title and Label roles) [29].
- Use weight, size and color to show hierarchy, and keep that hierarchy intact when people change text size [8].
- If a custom font has thin weights, use sizes above the recommended minimums [7].

### Typeface choice and pairing

- Minimize the number of typefaces: "Mixing too many different typefaces can obscure your information hierarchy and hinder readability" and can make an interface look "poorly designed" [8].
- Most documents tolerate a second font; few tolerate a third [T3]. Each font should have a fixed job, such as headings versus body, and fonts should not be mixed inside a paragraph [T3].
- Serif plus sans is not the only valid pairing; two fonts that are clearly different can be mixed, and lower contrast between them can work better than high contrast [T3].
- Custom fonts must be legible at various sizes and distances [8].

### Line length and spacing

- Aim for an average line length of 45 to 90 characters including spaces [T1].
- Line spacing between 120% and 145% of the point size suits most text [T2].
- WCAG 1.4.12 (AA) requires that content survives users increasing line, paragraph, letter and word spacing without loss of content or function [1].

### Dynamic Type and font scaling

- Let people enlarge text to at least 200% [7]. WCAG 1.4.4 (AA) requires text to resize up to 200% without loss of content or function [1].
- Use the built-in text styles so Dynamic Type works; custom fonts must also scale [8].
- When text gets larger, prioritize the content people care about; not every word needs to grow at the same rate [8]. Meaningful icons should grow with the text [8].
- Android scales `sp` with the user's font preference; "Always specify font sizes in sp units" [26].
- In React Native, `allowFontScaling` makes text respect the system Text Size setting, and `maxFontSizeMultiplier` caps how far a given text node can scale [35]. A cap below 2 would break the ADR-0020 200% baseline **(editorial)**.

## 2. Color

### Palette and roles

- Choose a limited palette that coordinates with the app logo [9].
- Do not use the same color to mean different things, and make every color work in light, dark and increased-contrast contexts [9].
- Use color sparingly on top of translucent materials such as Liquid Glass tab bars [9].
- Consider how colors are perceived in other cultures [9].
- Material 3 defines roles (primary, surface, error and so on) mapped to tones of a tonal palette. In light themes roles map to darker tones (for example `error40`) and in dark themes to lighter tones (`error80`) [30]. An accent therefore needs a lighter variant for dark mode, not the same hex value **(editorial, derived from [30])**.
- Do not redefine the meaning of system colors [9].

### Contrast: WCAG 2.2 AA

- Text: at least 4.5:1; large text (at least 18 pt, or 14 pt bold; roughly 24 px and 18.5 px) at least 3:1 [2]. The thresholds are strict: 4.499:1 fails [2].
- Exempt: disabled controls, pure decoration and logotypes [2].
- Non-text contrast (WCAG 1.4.11, AA): UI component boundaries, states and meaningful graphics need 3:1 against adjacent colors [1].
- Apple applies the same AA values and, if an app does not meet them by default, expects a higher-contrast scheme when Increase Contrast is on; check contrast in both light and dark appearances [7].
- Android recommends 4.5:1 for text below 18 sp (or bold below 14 sp) and 3:1 otherwise [24].

### APCA, as context

- APCA (Accessible Perceptual Contrast Algorithm) is "a new way to predict contrast for text and non-text content on self-illuminated displays" and is developed for emerging standards, but its readability criterion is still a draft [A2].
- WCAG 3.0 is a Working Draft (10 September 2026) and does not name a contrast algorithm: "The contrast algorithm used in WCAG 3 is yet to be determined" [4]. WCAG 2.2 AA remains the testable requirement.
- APCA guidance: Lc 90 preferred and Lc 75 minimum for body text; Lc 45 minimum for large headline text; Lc 15 is the floor for dividers and Lc 30 for solid icons [A1]. APCA claims to be polarity-aware and states that WCAG 2.x "cannot be used for guidance designing dark mode" [A1].
- Apple names both WCAG and APCA as "popular standards of measure for color contrast" [7].

### Dark mode

- People expect apps to respect the system appearance; avoid an app-specific appearance setting [10]. This matches the v1 scope (no in-app theme switch).
- The dark palette uses dimmer backgrounds and brighter foreground colors; aim for sufficient contrast in every appearance [10].
- Soften images with white backgrounds in dark mode so they do not glow [10]. Book covers with white backgrounds are a case of this **(editorial)**.
- iOS uses base and elevated background sets to show depth when one dark surface sits above another [10].
- Shadows are less effective on dark backgrounds; Material shows elevation in dark themes with lighter, slightly tinted surfaces instead [30].

### Color blindness and meaning

- About one in twelve men has a color vision deficiency; red–green confusion is the most common type [38].
- WCAG 1.4.1 (A): color is not the only visual means of conveying information, indicating an action or prompting a response [1].
- Apple: convey information with more than color alone; avoid relying on color to indicate interactivity [7][9].
- Pair error color with an icon and text [N5].

## 3. Motion

### Purpose

- Add motion purposefully; "Don't add motion for the sake of adding motion." Gratuitous animation distracts and can cause physical discomfort [11].
- Do not use motion as the only way to communicate important information [11].
- Feedback animations should be brief and precise [11].
- Avoid adding motion to interactions that happen frequently [11].
- Let people cancel motion; do not make them wait for an animation before they can act [11].

### Durations

- Material duration tokens: short 50–200 ms, medium 250–400 ms, long 450–600 ms, extra-long 700–1000 ms; duration should grow with the area or distance an animation covers [27].
- NN/g: about 100 ms for simple feedback such as toggles, 200–300 ms for larger changes such as a sheet sliding in, 100–400 ms overall; exits can be shorter than entrances (for example 300 ms in, 200–250 ms out); "At 500ms, animations start to feel like a real drag" [N6].

### Easing and springs

- Material easing: standard `cubic-bezier(0.2, 0, 0, 1)`, standard decelerate `(0, 0, 0, 1)` for entering, standard accelerate `(0.3, 0, 1, 1)` for exiting, emphasized decelerate `(0.05, 0.7, 0.1, 1)` and emphasized accelerate `(0.3, 0, 0.8, 0.15)` [27].
- Ease-out suits entering elements; linear motion looks unnatural [N6].
- Material springs come in fast, default and slow speeds chosen by size or distance, and in two types: spatial springs for position, and effects springs for color and opacity, which must not overshoot [27].
- Feedback motion should follow people's gestures and expectations [11].

### Reduced motion

- Apple's reduced-motion approaches: tighten springs to reduce bounce, track animations to the gesture, avoid animating depth (z-axis), and replace x/y/z transitions with fades [7].
- Be cautious with fast-moving and blinking animations [7]. WCAG 2.2.2 (A): moving or blinking content that starts automatically and lasts more than five seconds needs a way to pause, stop or hide it [1].
- WCAG 2.3.3 (AAA): motion triggered by interaction can be disabled unless essential [1].
- `prefers-reduced-motion: reduce` signals that the user wants motion removed, reduced or replaced; scaling and panning large objects are vestibular triggers [33].
- React Native exposes `AccessibilityInfo.isReduceMotionEnabled()` and a `reduceMotionChanged` event on both platforms, and `prefersCrossFadeTransitions()` on iOS [34]. Reanimated's `useReducedMotion` reads the setting once at launch and does not re-render when it changes [36].

### What not to animate

- Frequent interactions, decorative loops and anything people must wait through [11].
- Large scaling or panning surfaces when reduced motion is on [33][7].
- Text inside error messages: "don't animate text" [N5].
- Skeleton shimmer can distract and cause accessibility problems [N3].

## 4. Interaction and UX

### Touch targets

- iOS minimum control size: 44×44 pt [7]. Android: at least 48×48 dp, "Larger is even better" [24].
- WCAG 2.5.8 (AA): pointer targets at least 24×24 CSS px, with spacing, inline and equivalent exceptions; 2.5.5 uses 44×44 CSS px and is recommended for important controls [3].
- Spacing between controls matters as much as size [7].

### Tab bars

- Use a tab bar for navigation, not for actions; keep it visible across sections; fewer tabs are easier [16].
- Do not disable or hide tab bar items even when their content is unavailable [16]. A guest's Library tab should explain what signing in unlocks rather than disappear **(editorial, derived from [16])**.
- Give every tab a label, single words where possible [16]. Material navigation bars hold three to five destinations, each with icon and label [28].
- Use badges only for critical information [16].

### Forms and validation

- Labels or instructions are required when input is needed (WCAG 3.3.2, A) [1].
- Errors must identify the field and describe the problem in text (3.3.1, A) and suggest a fix where possible (3.3.3, AA) [1].
- Do not ask for the same information twice in a process (3.3.7, A) [1]. Authentication must not rely on a cognitive test such as remembering or transcribing, which in practice means allowing paste and password managers (3.3.8, AA) [1].
- Show hints in text fields, use secure fields for passwords, size fields to the expected input, and validate when it makes sense [20].
- Validate after the user leaves the field, not while they type, except for complex inputs such as passwords [N5]. Do not show errors prematurely [N4].
- Place each message next to its field; a summary at the top can supplement but not replace inline messages [N5].
- Preserve the user's input when validation fails [N4].
- Positive tone, no blame; avoid "invalid", "illegal" and "incorrect" [N4]. Apple: "Choose a password with at least 8 characters" beats "That password is too short" [13].

### Empty, loading and error states

- Never leave a space blank: users cannot tell loading from failure from "nothing here" [N7]. Do not show "No results" while still loading [N7].
- Empty states explain what the area is for and link to the action that fills it [N7]. Apple: "Provide clear next steps on any blank screens" [13].
- Show something as soon as possible; placeholder content replaced as data arrives beats an empty wait [14].
- Response time limits: 0.1 s feels instant, 1 s keeps the flow of thought, 10 s is the limit of attention [N2].
- Under 1 s: no indicator. 2–10 s: skeleton (full-page loads) or spinner (single module). Over 10 s: progress bar with an estimate [N3].
- Skeletons are for page loads only, must contain content placeholders rather than an empty frame, and "do not replace performance-optimization efforts" [N3].
- Use a determinate progress indicator when duration is known [14].
- Error states say what happened and what to do, close to the problem [13][N1].
- Status messages must be announced to screen readers without moving focus (WCAG 4.1.3, AA) [1].

### Feedback and haptics

- Visibility of system status: show what the system is doing through timely feedback [N1].
- Use system haptic patterns according to their documented meaning (notification, impact, selection), avoid overuse, prefer short haptics for discrete events, and make haptics optional [17].
- Haptics supplement visual feedback; they never carry information alone [11][7].

### Permissions in context

- Request access only when the feature clearly needs it; avoid requesting at launch unless the app cannot work without it [18].
- Purpose strings: an active sentence saying how and why, not "Microphone access is needed for a better experience" [18].
- A pre-permission screen may have only one button, which opens the system alert [18].
- Trigger the request when the user taps the feature (for Dogear: the camera prompt when the barcode scanner opens) [N8]. Users granted access more often when a reason was given [N8].
- After denial, explain why the feature is unavailable and link straight to the relevant settings [N8].

### Onboarding and launch

- Launch instantly; restore previous state; no text on the launch screen; do not advertise on it [19].
- Teach through interaction; prefer context-specific tips over a single onboarding flow; postpone nonessential setup [15].
- NN/g: avoid onboarding where possible; deck-of-cards tutorials did not improve task performance. Asking for content preferences during onboarding is justified when the app needs them to start [N9]. Dogear's favorite-genre picker fits this exception **(editorial, derived from [N9])**.

## 5. Accessibility baseline and how to verify it

ADR-0020 sets six requirements. The table maps each to its standard and to a check per platform.

| Requirement | Standard | iOS | Android | Web |
| --- | --- | --- | --- | --- |
| WCAG 2.2 AA contrast, light and dark | 1.4.3, 1.4.11 [1] | Accessibility Inspector audit; Increase Contrast on [7][21] | Accessibility Scanner; Play pre-launch report "Low contrast" [25] | Contrast checker, WAI Easy Checks [5] |
| Text scaling to 200% without clipping | 1.4.4 [1]; 200% target [7] | Settings > Accessibility > Display & Text Size > Larger Text > Larger Accessibility Sizes [21] | Largest font size and display size; Compose UI Check [25] | Zoom to 200% and reflow at 320 CSS px (1.4.10) [1][5] |
| Screen-reader label on every control | 4.1.2 [1] | VoiceOver on a device (not available in Simulator) [21] | TalkBack linear navigation [25] | Screen reader plus Easy Checks for labels [5] |
| 44 pt / 48 dp targets | [7][24]; 2.5.8 [3] | Inspector audit [21] | Scanner and pre-launch "Touch target size" [25] | 24 CSS px minimum, 44 for key controls [3] |
| Reduced motion becomes a fade | [7]; 2.3.3 [1] | Reduce Motion on | Remove animations on; `isReduceMotionEnabled` [34] | `prefers-reduced-motion` [33] |
| No meaning by color alone | 1.4.1 [1] | Grayscale filter | Color correction preview in UI Check [25] | Grayscale review [5] |

Notes on labels:

- Descriptions say purpose and result, not appearance; do not include the control type ("Submit", not "Submit button"); make each description in a list unique; hide decorative elements from accessibility services [24].
- Test whether announcements are succinct, whether every element is reachable by swiping, and whether temporary messages are read aloud [25].
- Apple supports automated accessibility audits in UI tests [21].
- Mark the language of German passages on the web where the page language differs (WCAG 3.1.2, AA) [1].

## 6. Interface copy in English and German

### General

- Decide the app's voice and keep a list of common terms so wording stays consistent [13].
- Use a verb on buttons and links; "Send" works better than "Let's do it!"; avoid "Click here" [13].
- Choose title case or sentence case per element type and apply it everywhere [13].
- Use possessives sparingly ("Favorites", not "Your Favorites") and avoid "we" [13].
- Avoid interjections like "oops!" or "uh-oh" in errors [13]. Humor gets stale on repeated errors [N4].
- Speak the user's language rather than internal jargon [N1].
- For settings, link directly instead of describing where something is [13].
- Use curly quotes, never straight quotes, in typeset text [T4].

### German conventions

- **Du or Sie.** Microsoft's German style guide addresses users with "Sie" by default and with "du" for under-18 audiences, while asking for a less formal tone overall [37]. Apple's German consumer pages use "du" ("wenn du online Hardware … kaufen möchtest") [S8], and German trade press reports Apple has addressed store customers with "du" since 2009 [S7] **(secondary)**. A consumer reading app fits "du"; whichever is chosen must be used everywhere, including emails and legal-adjacent screens **(editorial)**.
- **Quotation marks.** German uses „…“ (low opening, high closing) [37].
- **Dashes.** The en dash (Halbgeviertstrich) is the German Gedankenstrich, with spaces; the em dash is "not used in German documentation" [37]. An em dash in German copy is a typographic error, not only an AI tell **(editorial, derived from [37])**.
- **Anglicisms and compounds.** English multi-word compounds take hyphens in German ("Visual Studio-Plug-in"); since 2024 the Rat für deutsche Rechtschreibung codifies anglicism spelling [37].
- **Length.** Translations expand most for short strings: 200–300% for strings of 1–10 characters, about 130% above 70 characters; German compounds may not wrap in tabs and labels [6]. Single-word tab labels are therefore the riskiest strings **(editorial, derived from [6][16])**.
- **Conversational tone.** Microsoft's German voice uses direct address and conjunctions for a natural tone and avoids third-person "Benutzer" [37].

## 7. AI tells in visual design and copy

This is the area with the least primary research. Treat each tell as a heuristic: the Wikipedia editors who maintain the largest list stress that signs are "descriptive, not prescriptive", that many appear in human writing, and that human and tool detection is unreliable [S1]. The goal for Dogear is not to dodge a detector but to avoid the defaults these tells come from, because each one marks a decision nobody made.

### Visual tells

Sources are design blogs and posts **(secondary)** unless noted.

| Tell | Why it reads as generated | Source |
| --- | --- | --- |
| Indigo or blue-to-purple gradient accents, gradient headline text, gradient CTA buttons | Tailwind UI's `bg-indigo-500` placeholder spread through templates and training data | [S2][S3][S4] |
| Inter or system-ui as the only typeface, no pairing | Default of most builders and component kits | [S2][S3][S4] |
| Centered hero with a generic headline, then three equal feature cards with line icons | The most-cited layout reflex | [S3][S4][S2] |
| Uniform rounded corners and soft low-opacity shadows on every surface | Component-kit defaults applied everywhere | [S2][S3] |
| Glassmorphism, 3D blobs, emoji as icons or emoji-led feature lists | Surface defaults | [S4] for emoji; glassmorphism and 3D blobs only from a search summary of further posts, unverified |
| Dark hero sections, bento grids | Templated landing pages | [S3] |
| Symmetrical, evenly spaced sections with no rhythm | No designer broke the grid | [S3] |
| Identical fade-in on scroll for every section | Decoration without purpose | [S4]; Apple: no motion for its own sake [11] |
| Synthetic illustrations, generated photos, no real screenshots or proof | No real product shown | [S4] |
| Generic alt text, default social images, boilerplate meta descriptions | Untouched scaffolding | [S4] |
| Templated markup with accessibility flaws | Shipped without review | [S4] |

Counter-moves for Dogear's direction **(editorial)**: real covers instead of illustrations; a single accent drawn from the paper-and-ink palette rather than indigo; a serif with a clear job for titles; spacing from tokens with deliberate variation in rhythm (a large cover, then tight metadata); real app screenshots on the website; corner radii and shadows chosen per component, not one value everywhere.

### Copy tells in English

- **Vocabulary.** A Science Advances study of biomedical abstracts found at least 13.5% of 2024 abstracts were processed with LLMs, detected through excess style words such as "delves", "underscores", "showcasing", "crucial", "potential", "intricate" and "notably" [R1]. Wikipedia's guide adds "tapestry", "testament", "pivotal", "fostering", "ensuring", "valuable insights" [S1].
- **Puffery and significance claims:** "stands as", "plays a vital role", "setting the stage for" [S1].
- **Copula avoidance:** "serves as", "boasts", "features" in place of "is" [S1].
- **Negative parallelisms:** "not only … but also", "it's not X, it's Y" [S1].
- **Rule of three:** lists of three for emphasis [S1].
- **Em-dash overuse** and excessive boldface [S1][S4].
- **Superficial -ing clauses** that claim analysis without content [S1].
- **Elegant variation:** swapping synonyms for the same thing [S1]. In UI this breaks the term list Apple asks for [13].
- **Swappable headlines:** "Supercharge…", "Elevate your…", "Build faster. Ship smarter." fit any product [S3] and search summaries **(secondary)**. Hedged copy and superlatives that make no concrete claim [S4].
- **Chatbot register:** collaborative phrasing addressed to the reader, section summaries [S1]. In UI: "Let's get started!", "Here's what you need to know" **(editorial)**.

Words to avoid in Dogear's English copy, compiled from the sources above plus the task brief: unlock, seamless(ly), elevate, supercharge, dive in, delve, journey, empower, effortless(ly), revolutionize, tapestry, testament, crucial, pivotal, robust, curated (when nothing is curated), "your reading journey". Exclamation marks are reserved for nothing **(editorial)**; Apple's "Send" over "Let's do it!" example points the same way [13].

### Copy tells in German

- Em dashes (Gedankenstriche) used more by chatbots than by humans, who use commas [S5] **(secondary)**. Newer models use them much less, and removing known tells makes others appear [S6] **(secondary)**.
- Stock phrases: „eine Vielzahl von Möglichkeiten“, „perfekt geeignet“, „optimal abgestimmt“; buzzwords „revolutionieren“, „optimiert“, „umfassend“; „nicht nur …, sondern auch“ [S5] **(secondary, via search summary)**.
- Corrective framing: „mehr als ein X – es ist ein Y“, „nicht einfach X“, „anstatt sich auf X zu verlassen“; explaining why things matter far more often than humans; „zuverlässig“ as a model-specific favorite [S6] **(secondary)**.
- Calques of English marketing verbs: „Entdecke …“, „Tauche ein in …“, „nahtlos“, „Erlebe …“, „Hebe … auf das nächste Level“. No source was found that measures these; they are listed from the task brief and should be verified against real usage **(editorial)**.
- Anglicisms where German has a plain word („Features“, „Content“, „Experience“), and English capitalization or hyphenation patterns carried over (missing Durchkopplung) [37] for the hyphenation rules; the anglicism point is **(editorial)**.
- Straight or English quotes („…“ is correct) and em dashes are typographic errors in German [37], and they also look machine-translated **(editorial)**.
- Mixed address (du and Sie in the same flow) **(editorial)**.

## 8. Store listings and the landing page

### App Store

- Name 30 characters, subtitle 30, promotional text 170, keywords 100 characters [22]; app names are limited to 30 characters [23].
- Name: simple, memorable, easy to spell, hinting at what the app does; subtitle: avoid generic claims like "world's best app" [22].
- Description: a concise paragraph and a short feature list; the first sentence matters most; no prices [22].
- Keywords: comma-separated, no spaces, no plurals of included words, no "app", no competitor names or trademarks [22][23].
- Up to 10 screenshots captured from the app's UI; the first one to three carry the search result; one benefit per screenshot; include at least one dark-mode screenshot if supported [22].
- Screenshots must show the app in use, not title art, login or splash screens [23]. No unverifiable claims in subtitles [23].
- Previews: up to three, 30 s, captured on device, localized [22].

### Google Play

- Title 30 characters; no emoji, repeated special characters, ALL CAPS (unless the brand), ranking claims ("#1"), price or promotion, or program names ("Editor's choice", "New") in title, icon or developer name [31].
- Description must be accurate, without "best game ever" claims or repeated keywords [31]. Short description: 80 characters [32].
- Screenshots: at least four at 1080 px for recommendations; show the real experience, no fingers or devices; key UI in the first three; taglines under 20% of the image; clean status bar; alt text up to 140 characters not starting with "image of" [32].
- Feature graphic 1024×500, key elements centered, no device frames or store badges, avoid plain white, black or dark gray backgrounds [32].

### Landing page

- The landing page is the place where the visual tells in section 7 cluster: centered hero, three cards, gradient CTA, stock illustration [S3][S4] **(secondary)**.
- Show real proof: actual screenshots and real numbers rather than generated imagery [S4] **(secondary)**; this matches the store rules that screenshots come from the real app [22][32].
- Write a headline that only Dogear could use **(editorial, from the "swappable headline" tell [S3])**.

---

## 9. Rules

Concrete, checkable rules for the `design-quality` skill. Source numbers point back to the evidence.

### Layout and spacing

1. Every spacing, radius and size value comes from `packages/design-tokens`; spacing steps are multiples of 4, with 8 for layout and component spacing [26] (ADR-0020).
2. Each screen has one primary focus, ordered first by importance; secondary items are grouped and visually quieter [12][N1].
3. Content and controls stay inside the safe area on every device size [12].
4. Interactive elements have about 12 pt of padding from neighbors if bezeled, about 24 pt if not [7].
5. Book covers render in one fixed 2:3 frame with a placeholder for missing covers; covers, not decoration, lead list and detail layouts (ADR-0020, [26]).
6. Vary rhythm deliberately: not every section or card uses the same size and spacing [S3] **(secondary)**.

### Typography

7. At most two families: the serif for titles, the sans for UI and body; never mix them inside a paragraph [8][T3].
8. Type sizes come from a named scale in tokens; body text is at least 16 sp / 17 pt, and nothing is smaller than 11 pt [7][29].
9. Body line height is 120–145% of the size; reading text on the web is 45–90 characters per line [T1][T2].
10. All text scales with system settings; no `maxFontSizeMultiplier` below 2 and no `allowFontScaling={false}` on content [35][1].
11. At 200% text size nothing clips or overlaps; rows reflow to stacked layouts [1][7].
12. No thin or ultralight weights below display sizes [7].
13. Curly quotes in English, „…“ in German; never straight quotes in UI strings [T4][37].

### Color

14. One accent color; it marks the primary action and selection only, and means the same thing everywhere [9].
15. Every text pair meets 4.5:1 (3:1 at 18 pt or 14 pt bold and above) in light and dark mode; control boundaries and meaningful icons meet 3:1 [1][2].
16. Each color token has a light and a dark value; dark mode uses dimmer surfaces and lighter, less saturated accents, not inverted hex values [10][30].
17. Dark mode shows elevation with lighter surfaces, not shadows [30][10].
18. Cover images with white backgrounds are slightly dimmed in dark mode [10].
19. No state or meaning is conveyed by color alone; errors carry an icon and text [1][N5].
20. Light mode background is a paper off-white, not pure white, and text is ink, not pure black (ADR-0020 direction) **(editorial)**.
21. No gradients on buttons, headlines or backgrounds; no indigo or purple accent [S2][S3][S4] **(secondary)**.

### Motion

22. Every animation has a stated purpose: feedback, orientation, or continuity; no decorative loops or scroll-triggered fade-ins [11][S4].
23. Durations come from tokens: about 100 ms for feedback, 200–300 ms for sheets and screen changes, nothing over 400 ms in normal UI; exits shorter than entrances [N6][27].
24. Entering motion uses decelerate easing, exiting uses accelerate; no linear motion for movement [27][N6].
25. Springs for position may bounce slightly; springs for opacity and color never overshoot [27].
26. With reduced motion on, every movement becomes a fade or an instant change; the setting is read at runtime and on change [7][34][36] (ADR-0020).
27. No animation blocks input; users can act or cancel mid-animation [11].
28. Frequent interactions (tab switches, list taps) get no custom motion beyond the platform's [11].
29. Skeleton shimmer stops under reduced motion [N3][33].

### Interaction

30. Touch targets are at least 44×44 pt on iOS and 48×48 dp on Android, including icon buttons; web targets at least 24×24 CSS px and 44 for primary controls [7][24][3].
31. Tab bar: five tabs, each with an icon and a one-word label; tabs are never hidden or disabled; no actions in the tab bar [16][28].
32. Every list and screen has four designed states: loading, empty, error, content [N7][14].
33. Under 1 s show nothing; full-screen loads show a skeleton of the real layout; single-module loads show a spinner; anything known to exceed 10 s shows determinate progress [N2][N3][14].
34. Empty states say what belongs here and offer the one action that fills it [N7][13].
35. "No results" is never shown before loading finishes [N7].
36. Form errors appear next to the field after the user leaves it, in text, with a fix; input is preserved [N4][N5][1].
37. Password and login fields allow paste and password managers; no input is asked twice [1].
38. Status changes (saved, error, offline) are announced to screen readers without moving focus [1].
39. Haptics use system patterns by meaning (success, warning, selection), only for discrete events, never as the only feedback [17].
40. Permissions are requested at the moment of use, with an active purpose string that states the benefit; denial leads to an explanation and a direct settings link [18][N8].
41. No onboarding carousel; first-run asks only for what the app needs to work (favorite genres) and teaches the rest in context [15][N9].
42. Launch screen has no text and no marketing; the app restores the previous tab [19].
43. Destructive actions ask once for confirmation and name what is lost; reversible actions offer undo instead [N1].

### Accessibility evidence

44. Every control has a screen-reader label that states purpose, not type; list items have unique labels; decorative images are hidden [24].
45. Every UI pull request includes screenshots in light and dark mode and in English and German (ADR-0020).
46. Before merge, a key screen is checked with VoiceOver or TalkBack, at the largest text size, with reduced motion and in grayscale [21][25][5].
47. Android builds pass Accessibility Scanner and the Play pre-launch accessibility report without touch-target, contrast or label findings [25].

### Copy (both languages)

48. Buttons are verbs naming the result ("Save review", „Rezension speichern“), not "OK" or "Let's go!" [13].
49. One term per concept, kept in a glossary for both languages; no synonym swapping [13][S1].
50. Sentence case for all UI text in English; one capitalization rule per element type [13].
51. No "we", few possessives ("Shelves", not "Your shelves") [13].
52. Errors say what happened and how to fix it, without blame, "oops" or "invalid" [13][N4].
53. No exclamation marks in UI copy **(editorial; see [13])**.
54. No emoji in UI copy, buttons, headings, store titles or feature lists [31][S4].
55. Em dashes are not used in German; in English at most one per screen, and never as a stylistic habit [37][S1].
56. German UI uses one form of address throughout, chosen once and recorded in the glossary (du recommended for a consumer app) [37][S7][S8] **(editorial choice)**.
57. German strings are checked at their real length in the narrowest layout (tabs, buttons, chips); short labels are given room for 2–3× expansion [6].
58. English compounds in German follow Durchkopplung (hyphenated), and plain German words are preferred over anglicisms [37].
59. Banned in English copy: unlock, seamless, elevate, supercharge, dive in, delve, journey, empower, effortless, revolutionize, tapestry, testament, crucial, pivotal, robust, game-changer [R1][S1][S3].
60. Banned in German copy: „Entdecke …“ as a headline opener, „Tauche ein“, „nahtlos“, „Erlebe …“, „eine Vielzahl von“, „perfekt geeignet“, „optimal abgestimmt“, „revolutionieren“, „umfassend“, „nicht nur …, sondern auch“, „mehr als nur …“ [S5][S6] **(partly editorial)**.
61. No triplet rhythm by default: lists have the number of items the facts need, and headlines are not three-beat slogans [S1].
62. Every headline and description makes a claim only Dogear could make (books, shelves, pages read), never a swappable slogan [S3][S4].

### Store listings and website

63. App name and Play title at most 30 characters; subtitle at most 30; Play short description at most 80; no emoji, ALL CAPS, rankings, prices or "free" [22][23][31][32].
64. First description sentence says what Dogear does in plain words [22].
65. Screenshots come from the real app with real-looking data, show the app in use (no login or splash), include a dark-mode shot, put the key UI in the first three, and keep captions under 20% of the image [22][23][32].
66. Store screenshots, previews and the landing page are localized for English and German [22].
67. Landing page: no centered hero with three feature cards, no stock or generated illustration, no gradient CTA; real screenshots and covers carry the page [S3][S4] **(secondary)**.
68. Alt text and meta descriptions are written per page; nothing starts with "image of" [32][S4].

---

## Sources

High-trust primary sources unless marked **(secondary)**.

### W3C

- [1] W3C, *Web Content Accessibility Guidelines (WCAG) 2.2*, Recommendation. https://www.w3.org/TR/WCAG22/
- [2] W3C WAI, *Understanding SC 1.4.3 Contrast (Minimum)*. https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum.html
- [3] W3C WAI, *Understanding SC 2.5.8 Target Size (Minimum)*. https://www.w3.org/WAI/WCAG22/Understanding/target-size-minimum.html
- [4] W3C, *WCAG 3.0*, Working Draft, 10 September 2026. https://www.w3.org/TR/wcag-3.0/
- [5] W3C WAI, *Easy Checks – A First Review of Web Accessibility*. https://www.w3.org/WAI/test-evaluate/preliminary/
- [6] W3C Internationalization, *Text size in translation*. https://www.w3.org/International/articles/article-text-size.en

### Apple

- [7] Apple HIG, *Accessibility*. https://developer.apple.com/design/human-interface-guidelines/accessibility
- [8] Apple HIG, *Typography*. https://developer.apple.com/design/human-interface-guidelines/typography
- [9] Apple HIG, *Color*. https://developer.apple.com/design/human-interface-guidelines/color
- [10] Apple HIG, *Dark Mode*. https://developer.apple.com/design/human-interface-guidelines/dark-mode
- [11] Apple HIG, *Motion*. https://developer.apple.com/design/human-interface-guidelines/motion
- [12] Apple HIG, *Layout*. https://developer.apple.com/design/human-interface-guidelines/layout
- [13] Apple HIG, *Writing*. https://developer.apple.com/design/human-interface-guidelines/writing
- [14] Apple HIG, *Loading*. https://developer.apple.com/design/human-interface-guidelines/loading
- [15] Apple HIG, *Onboarding*. https://developer.apple.com/design/human-interface-guidelines/onboarding
- [16] Apple HIG, *Tab bars*. https://developer.apple.com/design/human-interface-guidelines/tab-bars
- [17] Apple HIG, *Playing haptics*. https://developer.apple.com/design/human-interface-guidelines/playing-haptics
- [18] Apple HIG, *Privacy*. https://developer.apple.com/design/human-interface-guidelines/privacy
- [19] Apple HIG, *Launching*. https://developer.apple.com/design/human-interface-guidelines/launching
- [20] Apple HIG, *Text fields*. https://developer.apple.com/design/human-interface-guidelines/text-fields
- [21] Apple Developer, *Performing accessibility testing for your app*. https://developer.apple.com/documentation/accessibility/performing-accessibility-testing-for-your-app
- [22] Apple, *Creating your product page*. https://developer.apple.com/app-store/product-page/
- [23] Apple, *App Review Guidelines*, 2.3 Accurate Metadata. https://developer.apple.com/app-store/review/guidelines/

### Google and Android

- [24] Android Developers, *Make apps more accessible*. https://developer.android.com/guide/topics/ui/accessibility/apps
- [25] Android Developers, *Test your app's accessibility*. https://developer.android.com/guide/topics/ui/accessibility/testing
- [26] Android Developers, *Grids and units*. https://developer.android.com/design/ui/mobile/guides/layout-and-content/grids-and-units
- [27] Material Components for Android, *Motion* (Material 3 easing, duration and spring tokens). https://github.com/material-components/material-components-android/blob/master/docs/theming/Motion.md
- [28] Material Components for Android, *Navigation bar*. https://github.com/material-components/material-components-android/blob/master/docs/components/BottomNavigation.md
- [29] Material Components for Android, *Typography* (M3 baseline type scale). https://github.com/material-components/material-components-android/blob/master/docs/theming/Typography.md
- [30] Material Components for Android, *Dark theme* and *Color*. https://github.com/material-components/material-components-android/blob/master/docs/theming/Dark.md , https://github.com/material-components/material-components-android/blob/master/docs/theming/Color.md
- [31] Google Play Console Help, *Metadata policy*. https://support.google.com/googleplay/android-developer/answer/9898842
- [32] Google Play Console Help, *Add preview assets to showcase your app*. https://support.google.com/googleplay/android-developer/answer/9866151

The m3.material.io pages render client-side and could not be read by the research tools; the Material Components repository documents the same tokens and was used instead.

### Web platform and React Native

- [33] MDN, *prefers-reduced-motion*. https://developer.mozilla.org/en-US/docs/Web/CSS/@media/prefers-reduced-motion
- [34] React Native, *AccessibilityInfo*. https://reactnative.dev/docs/accessibilityinfo
- [35] React Native, *Text* (`allowFontScaling`, `maxFontSizeMultiplier`). https://reactnative.dev/docs/text
- [36] Software Mansion, *Reanimated: useReducedMotion*. https://docs.swmansion.com/react-native-reanimated/docs/device/useReducedMotion/

### Language and localization

- [37] Microsoft, *German Localization Style Guide*. https://aka.ms/german-styleguide

### Health

- [38] National Eye Institute, *Color Blindness*. https://www.nei.nih.gov/learn-about-eye-health/eye-conditions-and-diseases/color-blindness

### Nielsen Norman Group

- [N1] Jakob Nielsen, *10 Usability Heuristics for User Interface Design*. https://www.nngroup.com/articles/ten-usability-heuristics/
- [N2] Jakob Nielsen, *Response Times: The 3 Important Limits*. https://www.nngroup.com/articles/response-times-3-important-limits/
- [N3] NN/g, *Skeleton Screens 101*. https://www.nngroup.com/articles/skeleton-screens/
- [N4] NN/g, *Error-Message Guidelines*. https://www.nngroup.com/articles/error-message-guidelines/
- [N5] Rachel Krause, *10 Design Guidelines for Reporting Errors in Forms*. https://www.nngroup.com/articles/errors-forms-design-guidelines/
- [N6] NN/g, *Executing UX Animations: Duration and Motion Characteristics*. https://www.nngroup.com/articles/animation-duration/
- [N7] NN/g, *Designing Empty States in Complex Applications*. https://www.nngroup.com/articles/empty-state-interface-design/
- [N8] NN/g, *Permission Requests*. https://www.nngroup.com/articles/permission-requests/
- [N9] NN/g, *Mobile-App Onboarding*. https://www.nngroup.com/articles/mobile-app-onboarding/

### Typography

- [T1] Matthew Butterick, *Practical Typography: Line length*. https://practicaltypography.com/line-length.html
- [T2] Matthew Butterick, *Practical Typography: Line spacing*. https://practicaltypography.com/line-spacing.html
- [T3] Matthew Butterick, *Practical Typography: Mixing fonts*. https://practicaltypography.com/mixing-fonts.html
- [T4] Matthew Butterick, *Practical Typography: Straight and curly quotes*. https://practicaltypography.com/straight-and-curly-quotes.html

### Contrast research

- [A1] Andrew Somers, *APCA in a Nutshell*. https://git.apcacontrast.com/documentation/APCA_in_a_Nutshell
- [A2] Myndex, *SAPC-APCA* repository. https://github.com/Myndex/SAPC-APCA

### Research on AI-generated text

- [R1] Kobak, González-Márquez, Horvát, Lause, *Delving into LLM-assisted writing in biomedical publications through excess vocabulary*, Science Advances 2025. https://arxiv.org/abs/2406.07016

### Secondary sources

- [S1] **(secondary)** Wikipedia WikiProject AI Cleanup, *Signs of AI writing* (community advice page, not policy). https://en.wikipedia.org/wiki/Wikipedia:Signs_of_AI_writing
- [S2] **(secondary)** DEV Community, *Why every AI-built website looks the same: blame Tailwind's indigo-500*. https://dev.to/alanwest/why-every-ai-built-website-looks-the-same-blame-tailwinds-indigo-500-3h2p
- [S3] **(secondary)** 925 Studios, *AI Slop Fonts and Gradients: The Tells That Give Away AI Design* (design agency). https://www.925studios.co/blog/ai-slop-design-tells
- [S4] **(secondary)** Utsubo, *The "Built with AI" Tell: 12 Signals That Drop Trust in 2026* (design studio). https://www.utsubo.com/blog/built-with-ai-trust-signals-2026
- [S5] **(secondary)** t3n, *KI-Texte erkennen: Floskeln, Buzzwords, Gedankenstriche* (read via search summary only). https://t3n.de/news/ki-texte-erkennen-floskeln-buzzwords-gedankenstriche-chatgpt-1745388/
- [S6] **(secondary)** t3n, *KI-Texte erkennen: Phrasen von ChatGPT und Claude* (reports a Graphite Growth study). https://t3n.de/news/ki-texte-erkennen-phrasen-chatgpt-claude-1766310/
- [S7] **(secondary)** CIO.de, *Das Marketing kämpft mit der Höflichkeit* (read via search summary only). https://www.cio.de/article/3693922/das-marketing-kaempft-mit-der-hoeflichkeit.html
- [S8] Apple, *Kontakt* (German page, used as an example of Apple's "du"). https://www.apple.com/de/contact/

Several secondary sources sell design services, and purple gradients were a design trend before generative AI, so single tells are weak evidence on their own [S4][S1]. The rules above use them as defaults to avoid, not as proof of anything.
