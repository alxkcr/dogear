# Interaction, states and accessibility

(rN) is rule N in `docs/research/ui-quality.md` section 9; the verification table is in its section 5.

## The four states

Every screen and every list has a designed loading, empty, error and content state (r32).

- **Loading.** Under 1 s, show nothing. A full-screen load shows a skeleton shaped like the real layout; a single module shows a spinner; anything known to take over 10 s shows determinate progress (r33). A skeleton never stands in for making the request faster (§4).
- **Empty.** Say what belongs here and offer the one action that fills it: an empty shelf links to Search (r34). "No results" appears only after loading has finished (r35).
- **Error.** Say what happened and what to do next, next to the problem, with a retry where a retry can help (§4, r52).
- **Status.** Saved, error and offline changes are announced to screen readers without moving focus (r38).

## Navigation

- Four tabs: Home, Search, Shelf, Profile. Home leads with the books being read, as a row of cards, above the recommendations. Each tab has an icon and a one-word label; the tab bar holds destinations only (r31).
- Tabs stay visible for guests. A guest's Shelf explains what signing in adds and offers sign-in, instead of disappearing (r31, §4).
- The launch screen has no text and no marketing; the app reopens on the last tab (r42).
- First run asks only for what the app needs to work (favorite genres) and teaches the rest in context; no onboarding carousel (r41).

## Forms

- Every field has a visible label (§4, WCAG 3.3.2).
- Errors appear next to the field after the user leaves it, in text, with the fix; passwords may validate while typing. The user's input stays (r36).
- Login and password fields accept paste and password managers; nothing is asked twice (r37).
- Destructive actions confirm once and name what is lost ("Delete the review of *Middlemarch*?"); reversible actions offer undo instead (r43).

## Feedback and permissions

- Haptics use the system patterns by meaning (success, warning, selection), for discrete events only, always next to visible feedback (r39).
- Ask for a permission at the moment of use: the camera prompt appears when the barcode scanner opens. The purpose string is an active sentence naming the benefit. After a denial, explain what is unavailable and link straight to Settings (r40).

## Accessibility baseline (ADR-0020)

| Requirement | Rule | How to check |
| --- | --- | --- |
| WCAG 2.2 AA contrast, light and dark | r15 | iOS Accessibility Inspector, Android Accessibility Scanner, a contrast checker on web |
| Text scaling to 200% without clipping | r10, r11 | Largest accessibility text size on iOS, largest font and display size on Android, 200% zoom and 320 px reflow on web |
| Screen-reader label on every control | r44 | VoiceOver on a device, TalkBack linear navigation |
| Targets 44×44 pt iOS, 48×48 dp Android, 24 CSS px web (44 for primary controls) | r30 | Inspector audit, Scanner, Play pre-launch report |
| Reduced motion becomes a fade | r26 | Reduce Motion / Remove animations on; `prefers-reduced-motion` on web |
| No meaning by color alone | r19 | Grayscale filter |

- Labels state purpose and result, not the control type ("Add to shelf", not "Add button"). Each item in a list has a unique label ("Rate *Dune* 4 stars"). Decorative images are hidden from accessibility services (r44).
- Icon buttons meet the target size through padding or hit slop, not through a larger icon (r30).
- On web, mark German passages inside an English page with `lang="de"` (§5, WCAG 3.1.2).
- Before merge, check one key screen with VoiceOver or TalkBack, at the largest text size, with reduced motion and in grayscale (r46). Android builds pass the Scanner and the pre-launch report with no target, contrast or label findings (r47).
