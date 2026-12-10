# Repwise — Research Basis

Last reviewed: 10 December 2026. This document is the evidence base for the training engine
(`domain/engine`), the nutrition calculator (`domain/nutrition`) and the in-app Learn content.
Every rule that the code applies points back to a section here (see "Applied in app").

## How evidence is graded

| Grade | Meaning |
|---|---|
| **A — Strong** | Consistent findings across systematic reviews / meta-analyses or an evidence-based position stand from ACSM, WHO, ISSN or EFSA. |
| **B — Moderate** | A single meta-analysis with heterogeneity, a preprint meta-regression, or a narrative review by recognised researchers. |
| **C — Emerging / practice-based** | Small trials, expert consensus (Delphi), or established coaching practice with limited direct trial data. |
| **P — Product guardrail** | A conservative product decision, *not* a scientific claim. Labelled as such in the UI. |

Sources were located and checked via web search during the research phase. Where only an abstract
or press summary was read, that is stated. No reference here is invented; where a figure could not
be verified it is omitted.

---

## 1. Resistance training

### 1.1 Doing it at all matters most — and consistency beats complexity
- **Finding:** The 2026 ACSM position stand (an overview of 137 systematic reviews, >30,000
  participants) concludes that the largest gains come from moving from no resistance training to
  any regular resistance training; training all major muscle groups at least twice a week matters
  more than complex programming. Training to failure, specific equipment (machines vs free weights)
  and complex periodisation did not consistently change outcomes for the average healthy adult.
- **Grade:** A
- **Source:** ACSM, "Resistance Training Prescription for Muscle Function, Hypertrophy, and
  Physical Performance in Healthy Adults: An Overview of Reviews", *Medicine & Science in Sports &
  Exercise*, 2026 (ACSM summary page read; full text not accessed).
- **Applied in app:** Every generated programme hits each major muscle ≥2×/week when ≥3 days are
  available. Programmes are deliberately simple (fixed rotation, double progression). Home /
  bodyweight / band programmes are first-class, not a degraded mode.

### 1.2 Weekly volume (sets per muscle per week)
- **Finding:** Hypertrophy shows a graded dose–response with weekly sets; ~10+ weekly sets per
  muscle produced greater growth than fewer (Schoenfeld, Ogborn & Krieger 2017). ACSM 2026 gives
  "about 10 sets per muscle group per week" for hypertrophy. A 2024 meta-regression (Pelland et al.,
  preprint) finds continued but diminishing returns at higher volumes, with hypertrophy and
  strength having different dose–response curves. In trained men, higher volume increased
  hypertrophy but not strength (Schoenfeld et al. 2019).
- **Grade:** A for "≈10 sets is a sound target"; B for the shape of returns above ~20 sets.
- **Sources:** Schoenfeld BJ, Ogborn D, Krieger JW. *J Sports Sci* 2017 (online 2016);
  ACSM 2026; Pelland JC et al. SportRxiv preprint, Sept 2024 (not peer reviewed);
  Schoenfeld BJ et al. *MSSE* 2019;51(1):94–103.
- **Conflicts:** Optimal ceiling unknown; very high volumes have more fatigue/time cost.
- **Applied in app:** Weekly direct-set targets per major muscle — beginner 8–10, intermediate
  10–14, advanced 12–18 (hypertrophy-oriented goals). Strength-primary programmes use fewer
  accessory sets. The engine verifies totals after building a week (`VolumePlanner`).

### 1.3 Frequency
- **Finding:** Training a muscle at least twice per week produced more hypertrophy than once per
  week (Schoenfeld, Ogborn & Krieger 2016). When volume is equated, frequency matters little for
  hypertrophy; it appears to matter more for strength (Pelland 2024 preprint; Grgic et al. 2018).
- **Grade:** A (≥2×/week); B (beyond 2×).
- **Sources:** *Sports Med* 2016;46(11):1689–97; Grgic J, Schoenfeld BJ, Latella C. *J Sci Med
  Sport* 2019;22(3):361–70; Pelland 2024.
- **Applied in app:** Split selection by available days (3 → full body, 4 → upper/lower,
  5 → upper/lower + push/pull/legs, 6 → push/pull/legs ×2) — all give ≥2×/week per muscle.

### 1.4 Load and repetition ranges
- **Finding:** Hypertrophy is similar across a wide range of loads when sets are taken close to
  failure; maximal (1RM) strength gains are greater with heavy loads (Schoenfeld et al. 2017;
  Lopez et al. 2021 network meta-analysis). ACSM 2026: strength — ~80% 1RM, 2–3 sets per exercise;
  power — 30–70% 1RM moved as fast as possible.
- **Grade:** A
- **Sources:** Schoenfeld BJ, Grgic J, Ogborn D, Krieger JW. *JSCR* 2017;31(12):3508–23;
  Lopez P et al. *MSSE* 2021;53(6):1206–16; ACSM 2026.
- **Applied in app:** Hypertrophy: compounds 6–10, isolation 10–15 reps. Strength-primary: main
  lifts 3–6 reps (≈80–90% 1RM range), accessories 6–10. General fitness/fat loss/endurance:
  8–12 compounds, 12–15 isolation. Rep ranges are chosen partly for safety and practicality (very
  low-load sets to failure are uncomfortable; very heavy loads raise technique demands for novices).

### 1.5 Proximity to failure (RIR)
- **Finding:** Hypertrophy improves as sets end closer to failure, while strength gains are
  similar across a wide range of RIR (Robinson et al. 2024 meta-regressions). Failure vs
  non-failure showed no significant difference for hypertrophy in an earlier meta-analysis
  (Refalo et al. 2023), suggesting a possibly non-linear relationship. ACSM 2026: training to
  momentary failure is not necessary for the average healthy adult.
- **Grade:** B (the exact RIR–hypertrophy curve is uncertain; RIR self-estimates are imprecise,
  especially further from failure).
- **Sources:** Robinson ZP et al. *Sports Med* 2024;54(9); Refalo MC et al. *Sports Med*
  2023;53(3):649–65; ACSM 2026.
- **Applied in app:** Targets — beginners 2–3 RIR (learning technique, RIR accuracy is poor
  early), intermediate 1–3, advanced 1–2 on compounds and 0–1 allowed on the last set of
  isolation exercises. Failure is never required. Users may log RIR (optional) to steer progression.

### 1.6 Rest between sets
- **Finding:** A Bayesian meta-analysis found a small hypertrophy benefit for rest >60 s, with no
  appreciable further difference beyond ~90 s (Singer et al. 2024). Note this contrasts with older
  NSCA guidance favouring 30–90 s based on acute hormonal responses.
- **Grade:** B
- **Source:** Singer A et al. *Front Sports Act Living* 2024;6:1429789.
- **Applied in app:** Isolation 60–90 s; compounds 120–180 s; heavy strength sets 180–240 s.
  When time is short, the engine first trims rest toward the lower bound (never below 60 s),
  or pairs non-competing exercises (antagonist supersets) instead of rushing heavy compounds.

### 1.7 Range of motion
- **Finding:** Full ROM is trivially superior to partial ROM overall; partial reps performed at
  long muscle lengths may match or slightly exceed full ROM for hypertrophy (Wolf et al. 2023
  meta-analysis; Wolf et al. 2025 RCT found similar outcomes).
- **Grade:** B
- **Sources:** Wolf M et al. *Int J Strength Cond* 2023;3(1); Wolf M et al. *PeerJ* 2025;13:e18904.
- **Applied in app:** Exercise cues default to "full, controlled range"; technique notes emphasise
  the stretched position (e.g. RDL, incline curl, overhead triceps).

### 1.8 Progressive overload
- **Finding:** Long-term gains require progressively greater demand; load increases should follow
  performance rather than a calendar. ACSM's 2009 progression stand recommended small load
  increases (≈2–10%) once the target reps can be exceeded; the 2026 update stresses
  individualisation over rigid rules.
- **Grade:** A (principle) / C (exact increment sizes — practice-based).
- **Applied in app:** Double progression (`ProgressionEngine`): add reps within the range; only
  when *all* working sets reach the top of the range at the target effort, with no technique flag,
  is a load increase suggested (barbell lower body +2.5–5 kg, upper +2.5 kg, dumbbells to next
  pair, machines one stack step). Never more than one increase per session; no increase after an
  incomplete session, a "form broke down" flag or a low-readiness check-in.

### 1.9 Exercise selection, order, compound vs isolation
- **Finding:** Compound movements train several muscles efficiently; isolation exercises add
  targeted volume. Exercises performed earlier in a session tend to show better performance
  (classic order-effect research, e.g. Simão et al.). Equipment type (machine vs free weight) did
  not consistently matter for average adults (ACSM 2026).
- **Grade:** B
- **Applied in app:** Session order = highest-priority compound first, then secondary compounds,
  then isolation, then core. Beginners default to more stable variations (machines, goblet squat,
  dumbbells) with barbell lifts introduced as alternatives.

### 1.10 Deloading and fatigue management
- **Finding:** Deloading is ubiquitous but under-researched. A 2023 international Delphi consensus
  of strength and physique coaches describes deloads as planned reductions in training demand
  (commonly volume and/or intensity) every few weeks, adjusted to the individual. Evidence is
  practice-based.
- **Grade:** C
- **Sources:** Bell L et al. *Sports Med Open* 2023;9:87; Bell L et al. *Front Sports Act Living*
  2022 (coach interviews).
- **Applied in app:** Planned deload week every 6 weeks for intermediate/advanced users (8 for
  beginners): ~half the sets, same exercises, +2 RIR. A reactive deload is *suggested* (never
  forced) after repeated stalls or 3 of the last 4 check-ins reporting high fatigue.

### 1.11 Returning after missed training
- **Finding:** Short breaks cause modest detraining that is regained quickly; there is no single
  agreed protocol for re-entry loads.
- **Grade:** C / P
- **Applied in app (product guardrail):** The programme is a *rotation*, so a missed day simply
  shifts the next session — no "catch-up" doubling. After >10 days off, the first session back
  uses −10% load and −1 set per exercise; after >21 days, −20%.

### 1.12 Warm-up and cool-down
- **Finding:** Warm-ups improve performance acutely; specific warm-up sets (ramping toward the
  working load) are standard practice. Evidence that warm-ups prevent injury is mixed. Static
  stretching before lifting is not required.
- **Grade:** B (performance) / C (injury)
- **Applied in app:** 5 min general warm-up + 2–3 ramp sets (≈40/60/80% of working load) for the
  first compound of each session and 1 ramp set for later compounds that use a new pattern.
  Cool-down is optional and not counted toward session time.

### 1.13 Cardio alongside lifting
- **Finding:** Concurrent aerobic + strength training does not compromise whole-muscle hypertrophy
  or maximal strength; explosive strength may be blunted, especially when both are done in the same
  session (Schumann et al. 2022). Fibre-level hypertrophy may be slightly reduced, particularly with
  running vs cycling (Lundberg et al. 2022). WHO recommends 150–300 min/week moderate (or 75–150
  vigorous) aerobic activity plus muscle-strengthening on ≥2 days.
- **Grade:** A
- **Sources:** Schumann M et al. *Sports Med* 2022;52(3):601–12; Lundberg TR et al. *Sports Med*
  2022;52(10):2391–403; Bull FC et al. *Br J Sports Med* 2020;54(24):1451–62.
- **Applied in app:** Cardio blocks are placed *after* lifting (or on non-lifting days). Fat-loss,
  endurance and general-fitness goals add 10–20 min zone-2 style cardio when the time budget
  allows; cycling is preferred when hypertrophy is primary.

### 1.14 Mobility and flexibility
- **Finding:** Full-ROM resistance training itself improves flexibility; dedicated mobility work
  is useful where a person lacks the range for an exercise. Evidence for generic mobility routines
  improving lifting outcomes is limited.
- **Grade:** C
- **Applied in app:** No separate mobility programme in v1; exercise pages suggest regressions when
  range is limited (e.g. heel-elevated goblet squat).

### 1.15 Beginners vs intermediate/advanced
- **Finding:** Novices progress quickly on low volumes; experienced lifters need more volume and
  closer proximity to failure for continued hypertrophy and progress more slowly (Morton et al.
  2018 notes training status moderates responses; ACSM 2026 stresses individualisation).
- **Applied in app:** Experience sets weekly volume, RIR targets, exercise complexity and deload
  frequency.

### 1.16 Exercise limitations and injuries
- **Applied in app (product guardrail P):** Users may voluntarily flag areas to go easy on (knee,
  lower back, shoulder, elbow, wrist, hip). The engine only *avoids* exercises that load those
  areas heavily and prefers supported variations. It never diagnoses or prescribes rehabilitation;
  the UI says to consult a qualified professional for pain or injury.

---

## 2. Nutrition

### 2.1 Energy expenditure
- **Finding:** Among common predictive equations, Mifflin–St Jeor predicted RMR within 10% of
  measured values in more non-obese and obese adults than other equations (Frankenfield et al.
  2005). Accuracy is lower for athletes and under-represented groups (O'Neill et al. 2023 found
  athlete-specific equations often perform better in athletes).
- **Grade:** A (as the best general-population estimate); individual error is substantial.
- **Sources:** Frankenfield D et al. *J Am Diet Assoc* 2005;105(5):775–89; O'Neill JER et al.
  *Sports Med* 2023;53(12):2373–98.
- **Applied in app:** BMR = Mifflin–St Jeor; maintenance = BMR × activity factor
  (1.2 / 1.375 / 1.55 / 1.725 / 1.9). The UI explains this is an estimate and offers a
  weight-trend-based adjustment after 14+ days of logging. If sex is not provided, the mean of the
  two equations is used and labelled.

### 2.2 Rate of weight loss
- **Finding:** In elite athletes, a slower rate (~0.7% body weight/week) preserved lean mass and
  improved strength better than ~1.4%/week during the diet (Garthe et al. 2011); by 12 months the
  groups did not differ. Contest-prep reviews suggest 0.5–1%/week to maximise muscle retention
  (Helms et al. 2014).
- **Grade:** B
- **Sources:** Garthe I et al. *IJSNEM* 2011;21(2):97–104; Helms ER, Aragon AA, Fitschen PJ.
  *JISSN* 2014;11:20.
- **Applied in app:** Fat-loss target 0.5% BW/week by default (user can pick 0.25–1.0%).
  Deficit capped at 25% of maintenance. **Product guardrail (P):** intake never set below the
  higher of estimated BMR or 1,200 kcal (female) / 1,500 kcal (male); targets below that are
  rejected with an explanation.

### 2.3 Rate of weight gain
- **Finding:** For novice/intermediate trainees, a ~10–20% energy surplus targeting ~0.25–0.5%
  BW/week is suggested; advanced lifters should be more conservative (Iraki et al. 2019, narrative
  review). Whether a surplus is required to maximise hypertrophy is debated (Slater et al. 2019).
- **Grade:** B/C
- **Applied in app:** Muscle gain: target 0.5%/week (beginner), 0.35% (intermediate), 0.25%
  (advanced); surplus capped at 15% of maintenance. Recomposition: −5% of maintenance.

### 2.4 Protein
- **Finding:** Protein supplementation enhances RT-induced gains in strength and size; gains in
  fat-free mass plateau at ~1.6 g/kg/day total intake (95% CI upper bound ~2.2) (Morton et al.
  2018). ISSN recommends 1.4–2.0 g/kg/day for exercising individuals, in doses of ~0.25 g/kg
  (20–40 g) spread every 3–4 h (Jäger et al. 2017). During energy restriction, higher intakes
  (~1.8–2.7 g/kg, or 2.3–3.1 g/kg fat-free mass) help preserve lean mass (Helms et al. 2014;
  Murphy, Hector & Phillips 2015).
- **Grade:** A
- **Sources:** Morton RW et al. *Br J Sports Med* 2018;52(6):376–84; Jäger R et al. *JISSN*
  2017;14:20; Helms ER et al. *IJSNEM* 2014;24(2):127–38; Murphy CH, Hector AJ, Phillips SM.
  *Eur J Sport Sci* 2015;15(1):21–8.
- **Conflict:** ICMR-NIN *Dietary Guidelines for Indians* (May 2024) discourage protein
  *supplements* for muscle building, citing risks of prolonged very high intakes and the
  ~1.6 g/kg plateau. The app's targets are achievable from food and the app never promotes
  supplements; protein powder is listed only as a neutral food item.
- **Applied in app:** Protein target 1.6 g/kg (maintenance/gain), 2.0 g/kg (fat loss), 1.4 g/kg
  (endurance-primary); shown with the evidence range. If BMI ≥ 30, protein is computed from the
  weight at BMI 25 (reference-weight approach, labelled P) to avoid inflated targets. Suggested
  per-meal amount = 0.3 g/kg across 3–5 meals.

### 2.5 Plant-based / vegetarian protein
- **Finding:** With protein matched at ~1.6 g/kg/day, an exclusively plant-based diet supported
  similar strength and muscle gains to an omnivorous diet in young men (Hevia-Larraín et al. 2021);
  vegan and omnivorous high-protein diets supported comparable myofibrillar protein synthesis and
  hypertrophy (Monteyne et al. 2023).
- **Grade:** B
- **Sources:** *Sports Med* 2021;51(6):1317–30; *J Nutr* 2023;153(6):1680–95.
- **Applied in app:** Same protein targets for all diet types. For vegetarian/vegan users the app
  suggests combining sources (dal + rice, soy, paneer/curd where applicable) and notes that
  reaching targets may need more planning.

### 2.6 Carbohydrate, fat, fibre
- **Finding:** EFSA reference intakes: carbohydrate 45–60% of energy, fat 20–35%, dietary fibre
  25 g/day for adults. ICMR-NIN 2024 recommends limiting added sugar (<5% energy) and
  ultra-processed food.
- **Grade:** A (reference intakes)
- **Sources:** EFSA NDA Panel opinions, March 2010; ICMR-NIN DGI 2024.
- **Applied in app:** Fat = 25% of energy (never below 20%), carbohydrate = remainder, fibre goal
  ≥ 25 g.

### 2.7 Meal timing and distribution
- **Finding:** Protein before or after training are both effective; distributing doses every 3–4 h
  is reasonable; total daily intake matters most (Jäger et al. 2017).
- **Grade:** B
- **Applied in app:** No meal-timing rules are enforced; Learn content explains the evidence.

### 2.8 Hydration
- **Finding:** EFSA adequate intake for total water (beverages + food) is 2.0 L/day for women and
  2.5 L/day for men under moderate activity and temperature.
- **Grade:** A (reference value; individual needs vary with heat and activity)
- **Source:** EFSA NDA Panel, *EFSA Journal* 2010;8(3):1459.
- **Applied in app:** Drink target = 80% of the EFSA total-water AI (roughly 20% comes from food)
  + 500 ml on training days (P: practical heuristic). Users can override.

### 2.9 Supplements
| Supplement | Evidence | Source | App stance |
|---|---|---|---|
| Creatine monohydrate | A — improves high-intensity performance and training adaptations; 3–5 g/day; long-term use safe in healthy people | Kreider RB et al. *JISSN* 2017;14:18 | Explained in Learn, not pushed |
| Caffeine | A — 3–6 mg/kg improves performance; can impair sleep | Guest NS et al. *JISSN* 2021;18:1 | Explained in Learn with sleep caveat |
| Protein powder | A as a convenient protein source; no benefit beyond adequate total intake | Morton 2018; ICMR-NIN 2024 | Neutral food item only |
| Most others (BCAAs with adequate protein, fat burners, testosterone boosters) | Weak / not supported | — | Listed under myths |

### 2.10 Food composition data
- **Sources:** Longvah T, Ananthan R, Bhaskarachary K, Venkaiah K. *Indian Food Composition Tables
  2017*, ICMR-NIN (528 key foods, analysed mostly in raw form); USDA FoodData Central for cooked
  staples and packaged generics.
- **Limitations:** IFCT 2017 lists raw foods and does not include composite dishes (e.g. chapati,
  curries). Composite Indian dishes in the app are therefore **estimated from standard recipes and
  labelled "Estimated"** in the UI. Values in `FoodDatabase.kt` were transcribed manually; a
  verification pass against IFCT 2017 / FDC is listed in the README as release work.

---

## 3. Recovery and lifestyle

### 3.1 Sleep
- **Finding:** One night of total sleep deprivation reduced postprandial muscle protein synthesis
  by 18% and created a catabolic hormonal environment in young adults (Lamon et al. 2021). Chronic
  sleep loss is associated with poorer body composition outcomes.
- **Grade:** B (mechanistic, small sample)
- **Source:** Lamon S et al. *Physiol Rep* 2021;9(1):e14660.
- **Applied in app:** Readiness check-in asks about sleep; poor sleep holds progression for that
  session (never adds load). Learn article on sleep.

### 3.2 Rest days, overtraining and stress
- **Finding:** Functional overreaching is part of normal training; non-functional overreaching
  and overtraining syndrome are associated with excessive load with insufficient recovery,
  and are diagnosed clinically (ECSS/ACSM joint consensus, Meeusen et al. 2013).
- **Grade:** B/C
- **Applied in app:** Rest days are planned and never break streaks. Fatigue trends suggest (not
  force) a lighter week.

### 3.3 Consistency and habit formation
- **Finding:** Time to reach habit automaticity averaged 66 days (range 18–254) in a real-world
  study; a single missed day did not materially affect habit formation (Lally et al. 2010).
- **Grade:** B
- **Source:** Lally P et al. *Eur J Soc Psychol* 2010;40(6):998–1009 (via UCL summary).
- **Applied in app:** Streaks are *weekly* (did you hit your planned sessions this week?) so a
  rest day or a single miss never resets progress. Users can pause for illness/travel. No loss
  framing, no push to train on planned rest days.

---

## 4. Platform research (wearables)

- **Health Connect:** Android's on-device health data hub. Workouts are written as
  `ExerciseSessionRecord`; heart rate, steps, calories and sleep each require separate read/write
  permissions, and background or historical reads need additional permissions. Samsung Health
  syncs Galaxy Watch data to Health Connect (supported since Samsung Health 6.22.5); continuous
  heart-rate data is not sent to the phone immediately, for battery reasons.
- **Samsung Health Data SDK (v1.1.0, Mar 2026):** reads selected Samsung Health data on Android
  phones (including non-Samsung); writing data requires a Samsung partnership.
- **Samsung Health Sensor SDK:** runs on Galaxy Watch4+ (Wear OS powered by Samsung) and provides
  raw/processed sensor data (accelerometer, heart rate + IBI, PPG, skin temperature, ECG, BIA,
  EDA). Requires a partner request/approval and a physical watch (no emulator).
- **Decision:** v1 has no wearable dependency. A `HealthDataSource` interface is defined in the
  architecture so a Health Connect implementation (phone, no partnership needed) can be added
  first; a Wear OS companion using Health Services / Sensor SDK is a later phase.

---

## 5. Reference list (chronological)

1. Lally P, van Jaarsveld CHM, Potts HWW, Wardle J. How are habits formed. *Eur J Soc Psychol*, 2010.
2. EFSA NDA Panel. Dietary Reference Values for water. *EFSA Journal* 2010;8(3):1459. (Plus
   carbohydrate/fibre/fat opinions, March 2010.)
3. Garthe I et al. Effect of two different weight-loss rates… *IJSNEM* 2011;21(2):97–104.
4. Frankenfield D, Roth-Yousey L, Compher C. Comparison of predictive equations for RMR.
   *J Am Diet Assoc* 2005;105(5):775–89.
5. Helms ER et al. Protein during caloric restriction in lean athletes. *IJSNEM* 2014;24(2):127–38.
6. Helms ER, Aragon AA, Fitschen PJ. Natural bodybuilding contest preparation. *JISSN* 2014;11:20.
7. Murphy CH, Hector AJ, Phillips SM. Protein intake in managing weight loss in athletes.
   *Eur J Sport Sci* 2015;15(1):21–8.
8. Schoenfeld BJ, Ogborn D, Krieger JW. Frequency and hypertrophy. *Sports Med* 2016;46(11):1689–97.
9. Schoenfeld BJ, Ogborn D, Krieger JW. Weekly volume dose–response. *J Sports Sci* 2017.
10. Schoenfeld BJ, Grgic J, Ogborn D, Krieger JW. Low- vs high-load. *JSCR* 2017;31(12):3508–23.
11. Jäger R et al. ISSN position stand: protein and exercise. *JISSN* 2017;14:20.
12. Kreider RB et al. ISSN position stand: creatine. *JISSN* 2017;14:18.
13. Longvah T et al. *Indian Food Composition Tables 2017*. ICMR-NIN, Hyderabad.
14. Morton RW et al. Protein supplementation meta-analysis. *Br J Sports Med* 2018;52(6):376–84.
15. Schoenfeld BJ et al. Volume and hypertrophy in trained men. *MSSE* 2019;51(1):94–103.
16. Grgic J, Schoenfeld BJ, Latella C. Frequency review. *J Sci Med Sport* 2019;22(3):361–70.
17. Iraki J et al. Off-season bodybuilder nutrition. *Sports* 2019;7(7):154.
18. Bull FC et al. WHO 2020 guidelines. *Br J Sports Med* 2020;54(24):1451–62.
19. Guest NS et al. ISSN position stand: caffeine. *JISSN* 2021;18:1.
20. Lamon S et al. Acute sleep deprivation and MPS. *Physiol Rep* 2021;9(1):e14660.
21. Lopez P et al. Load effects network meta-analysis. *MSSE* 2021;53(6):1206–16.
22. Hevia-Larraín V et al. Plant-based vs omnivorous diet. *Sports Med* 2021;51(6):1317–30.
23. Schumann M et al. Concurrent training. *Sports Med* 2022;52(3):601–12.
24. Lundberg TR et al. Concurrent training and fibre hypertrophy. *Sports Med* 2022;52(10):2391–403.
25. Refalo MC et al. Proximity to failure. *Sports Med* 2023;53(3):649–65.
26. Wolf M et al. Partial vs full ROM. *Int J Strength Cond* 2023;3(1).
27. Bell L et al. Deloading Delphi consensus. *Sports Med Open* 2023;9:87.
28. O'Neill JER et al. RMR equations in athletes. *Sports Med* 2023;53(12):2373–98.
29. Monteyne AJ et al. Vegan vs omnivorous high-protein diets. *J Nutr* 2023;153(6):1680–95.
30. Robinson ZP et al. Proximity-to-failure meta-regressions. *Sports Med* 2024;54(9).
31. Singer A et al. Inter-set rest meta-analysis. *Front Sports Act Living* 2024;6:1429789.
32. Pelland JC et al. Volume & frequency dose–response (preprint). SportRxiv, 2024.
33. ICMR-NIN. *Dietary Guidelines for Indians*, May 2024.
34. Wolf M et al. Lengthened partials vs full ROM. *PeerJ* 2025;13:e18904.
35. ACSM. Resistance training prescription… overview of reviews. *MSSE*, 2026.
