# Repwise — Product Specification (v1.0)

## Positioning
A personal trainer and tracker in your pocket that answers five questions every day:
1. **What should I do today?** → Home shows the next session in a coherent programme.
2. **How do I perform each exercise?** → Every exercise has an original animated demonstration,
   cues, mistakes, breathing and safety notes.
3. **How much weight, sets and reps?** → Prescription per exercise plus double-progression
   suggestions from your own history.
4. **Am I progressing and recovering?** → Progress tab: consistency, PRs, volume, e1RM trends,
   weight trend, readiness history.
5. **What should I eat?** → Personalised, explained targets and a fast food log with Indian foods.

## Principles
Evidence-based (see `RESEARCH.md`), offline-first, private by default, no fake AI, no manipulative
gamification, minimal cognitive load, every control does something.

## Feature priorities

| P | Feature | v1 status |
|---|---|---|
| P0 | Progressive onboarding (7 short steps, editable later) | Built |
| P0 | Programme generator (split, exercise selection, volume, reps, RIR, rest) + plan explanation | Built |
| P0 | Time-adaptive sessions (20–90 min) with change log | Built |
| P0 | Live workout: log weight/reps/RIR, previous performance, rest timer (sound/vibration), skip, substitute, pause, finish, reopen | Built |
| P0 | Exercise library with original Canvas animations, body map, cues | Built (50+ exercises) |
| P0 | Double progression + re-entry after breaks + deload | Built |
| P0 | Nutrition targets (Mifflin–St Jeor, explained, manually adjustable) | Built |
| P0 | Food log: search, Indian foods, custom foods, saved meals, g/ml/servings, meal categories, water | Built |
| P0 | Progress: calendar, weekly frequency, weekly streak with pause, PRs, volume, muscle sets/week | Built |
| P0 | Body: weight log + trend (EMA), measurements, optional progress photos (app-private) | Built |
| P1 | Learn: 12 evidence-backed articles with references | Built |
| P1 | Reminders: workout, meals, hydration, weight, weekly summary — user-controlled | Built |
| P1 | Data export / import (JSON), delete all data | Built |
| P2 | Health Connect sync, Wear OS companion | Architecture seam only |
| P2 | Cloud backup / accounts | Deliberately not built (see ARCHITECTURE.md) |

## Primary user journeys
1. **First run:** Welcome → About you → Goals → Schedule → Equipment → Experience & preferences →
   Lifestyle & diet → "Your plan" (split, why it was chosen, weekly volume, nutrition targets) →
   Home.
2. **Train today:** Home "Start" → Session preview (adjust minutes, optional readiness check) →
   Live workout → Summary (volume, PRs, next-time suggestions) → Home.
3. **Short on time:** Session preview → choose 30 min → see exactly what was trimmed and why.
4. **Machine taken:** Live workout → "Substitute" → same-pattern alternatives filtered by equipment.
5. **Log lunch:** Nutrition → Lunch "+" → search "dal" → pick serving (1 katori) → added.
6. **Check progress:** Progress → week streak, sessions, PRs, weight trend.
7. **Change life circumstances:** Profile → Training setup → change days/goal → programme
   regenerated; history preserved.

## Data captured (and why)
Only what changes recommendations: age, sex (optional; affects BMR only), height, weight, target
weight, experience, goals, schedule, equipment, preferences, voluntarily-declared limitation
areas, activity level, sleep estimate, diet type, allergies. No name, email, location or contacts.

## Out of scope (v1)
Social features, coaching marketplace, barcode scanning (needs a network food API), AI chat,
wearable sync, iOS/web.
