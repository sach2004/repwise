# Repwise — Design System

The animated exercise figure is the one bold element. Everything around it stays quiet: graphite
and chalk surfaces, one ember accent used sparingly, and type that reads like a scoreboard.

## Principles
- **The movement is the hero.** Demos play inline wherever an exercise is the subject (Today card,
  live workout, exercise detail), not behind an info button.
- **One accent, spent carefully.** Ember marks the primary action, progress, and the working muscle.
  Selection states are monochrome (inverted chips and thumbs) so the accent stays meaningful.
- **Motion answers touch.** Springs on every press, slide and toggle. Non-user motion is limited to
  the demos and one orchestrated moment per flow (plan reveal, workout complete).
- **Clean, not empty.** No borders around cards, no all-caps labels, one line of supporting text at most.

## Colour
"Iron" (dark) and "Chalk" (light). Nutrition data uses competition-plate colours.

| Token | Chalk (light) | Iron (dark) | Use |
|---|---|---|---|
| `bg` | #F2F2F0 | #0E0F12 | App background |
| `surface` | #FFFFFF | #17191D | Cards, sheets |
| `surfaceAlt` | #EBEBE8 | #202328 | Tonal buttons, tracks, inputs |
| `surfaceHigh` | #E0E0DC | #2A2E35 | Thumbs and raised controls |
| `stage` | #F7F7F5 | #14161A | Behind exercise figures |
| `textPrimary` | #131418 | #F2F1EE | Headings, numbers |
| `textSecondary` | #5C5F66 | #A3A5AC | Labels, body |
| `textTertiary` | #8E9198 | #6C6F77 | Hints |
| `accent` | #F0561D | #FF6A33 | Primary action, rings, working muscle |
| `accentInk` | #C9420C | #FF8A5C | Accent text and small icons |
| `selected` / `onSelected` | #131418 / #FFFFFF | #F2F1EE / #0E0F12 | Selected chips, thumbs, toggles |
| `positive` · `caution` · `critical` | #178A55 · #B7791F · #CF3434 | #3DD68C · #F5B921 · #FF6464 | Status only |
| Protein · carbs · fat · fibre · water | plate blue · yellow · green, violet, cyan | same family, brighter | Nutrition only |

## Typography
Archivo (SIL OFL, bundled as static instances; licence in `docs/licenses`). One family, two widths:
the condensed cut for display and numerals, the normal width for everything else. Tabular figures throughout.

| Style | Font | Size/line | Use |
|---|---|---|---|
| `hero` | Condensed Black | 76/76 | Wordmark, streak count |
| `display` | Condensed Black | 40/42 | Top-level screen titles, workout complete |
| `displaySmall` | Condensed Black | 30/32 | Card headlines (day name, exercise name) |
| `numberLarge` / `number` | Condensed Black / Bold | 36 / 24 | Weights, reps, timers, stats |
| `title` | SemiBold | 21/27 | Questions, sheet titles |
| `headline` | SemiBold | 17/22 | Card titles, pushed-screen titles |
| `body` / `bodyStrong` | Regular / Medium | 15/22 | Body text |
| `label` | Medium | 13/18 | Chips, buttons, metadata |
| `overline` | SemiBold | 13/18, sentence case | Section headings |
| `caption` | Regular | 12/16 | Sources, hints |

## Shape and spacing
4-pt grid (`xs 4 · s 8 · m 12 · l 16 · xl 24 · xxl 32`), 20 dp gutter. Cards 24 dp radius, no border.
Buttons, chips, segmented controls and the tab bar are full pills. Touch targets ≥ 48 dp; set logging 52–58 dp.

## Motion
| Token | Spec | Where |
|---|---|---|
| `press` | spring 0.6 / 900 | Every tappable surface sinks to ~0.965 and springs back (no ripples) |
| Thumbs and indicators | spring 0.72–0.78 / 520–600 | Tab bar, segmented controls, RIR picker |
| Screen push | spring 0.9 / 420, slide ⅓ + fade | Pushed screens; the live workout slides up as a modal |
| Tabs | fade-through + 0.985 scale | Switching tabs |
| Rolling digits | spring 0.8 / 500 per changed character | Steppers, timers, water |
| Rings and meters | spring sweep from zero | Calories, macros, rest ring (frame-driven) |
| `emphasized` | cubic (0.05, 0.7, 0.1, 1) | Plan reveal stagger, count-ups, chart draw-in |

**Exercise demos.** Keyframes are joined with C1-continuous splines (monotone cubic, so no joint
overshoots its validated range) and the whole phase is eased once, so the figure never stops at an
intermediate keyframe. Limbs are tapered, cylinder-shaded capsules; the working muscles glow ember
and brighten as they shorten; a fading trail follows the moving joint along a faint guide path; a
contact shadow tightens as the body nears the floor. Tap to pause; the detail screen adds a scrubber
and ½× speed. With system animations off, demos show static start and end frames.

## Navigation
Floating pill tab bar (Today · Train · Food · Progress · You) with a sliding indicator; the selected
icon switches to its filled form with a small pop. Learn lives under You and is linked in context.

## Reviewing the design
`gradle testDebugUnitTest -Pscreenshots` renders every main screen (Roborazzi) to
`app/build/outputs/roborazzi/`; CI uploads them as the `screenshots` artifact.
`tools/FigurePreview.kt` renders every exercise figure on the JVM (see `tools/README.md`).
