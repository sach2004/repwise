# Repwise — Design System

Restraint first: one accent colour, neutral surfaces, numbers as the hero, motion only where it
explains something (exercise animation, progress fills, timer).

## Colour
| Token | Light | Dark | Use |
|---|---|---|---|
| `bg` | #F6F6F4 | #0E0F11 | App background |
| `surface` | #FFFFFF | #17181B | Cards, sheets |
| `surfaceAlt` | #EEEEEB | #1F2024 | Inputs, inactive tracks |
| `line` | #E2E2DE | #2A2C31 | Hairlines (1 dp) |
| `textPrimary` | #121316 | #F2F2EF | Headings, numbers |
| `textSecondary` | #5E6066 | #A3A5AB | Labels, body |
| `textTertiary` | #8E9096 | #6F7177 | Hints |
| `accent` | #2F5BEA | #6E8FFF | Primary actions, active state, target muscles |
| `onAccent` | #FFFFFF | #0E0F11 | Text on accent |
| `positive` | #1F8A5B | #4CC38A | Completed sets, on-track |
| `caution` | #B7791F | #E3B341 | Deload, low readiness |
| `critical` | #C2412D | #FF7A66 | Destructive actions only |
| Macro: protein / carbs / fat / fibre | accent / #D08A1E / #C8507A / #2E9C8F | accent / #E7A84A / #E77FA3 / #4FC2B3 | Nutrition only |

No gradients, no glass, no decorative colour. Cards are separated by spacing and a hairline,
not by colour blocks.

## Typography (system sans, tabular numerals on all figures)
| Style | Size/line | Weight | Use |
|---|---|---|---|
| `display` | 34/40 | SemiBold | Big numbers only (timer, kcal remaining) |
| `title` | 22/28 | SemiBold | Screen titles |
| `headline` | 17/22 | SemiBold | Card titles |
| `body` | 15/21 | Regular | Body text |
| `label` | 13/18 | Medium | Field labels, chips |
| `caption` | 12/16 | Regular | Metadata, sources |
| `overline` | 11/14 | SemiBold, +0.6 tracking, uppercase | Section markers |

## Spacing & shape
4-pt grid: `xs 4 · s 8 · m 12 · l 16 · xl 24 · xxl 32`. Screen gutter 20 dp. Corner radius:
12 dp for cards, 10 dp for buttons/inputs, full for chips/rings. Touch targets ≥ 48 dp; set-logging
controls 56 dp.

## Components
`PrimaryButton`, `SecondaryButton`, `GhostButton`, `RCard`, `SectionLabel`, `ChoiceChip`,
`SegmentedControl`, `NumberStepper`, `MetricRing`, `LinearMeter`, `StatRow`, `EmptyState`,
`ExerciseFigure` (animation), `BodyMap`, charts (`LineTrendChart`, `WeekBars`).

## Motion
- 200 ms standard easing for state changes; 300 ms for sheet/screen transitions.
- Exercise demos: eased (sine in-out) keyframe interpolation, ~1.2 s concentric / ~2 s eccentric
  default tempo, loop with a short pause at each end; user can pause, scrub and slow to 0.5×.
- Honour system "Remove animations": demos show static start/end frames instead.

## Iconography
Material Symbols (outlined) at 22 dp, single weight. No emoji.

## Navigation
Bottom bar with five destinations: Today · Train · Nutrition · Progress · Profile. Learn lives
under Profile and is linked contextually (e.g. "What is RIR?" on the workout screen).
