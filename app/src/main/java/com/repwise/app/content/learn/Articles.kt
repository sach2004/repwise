package com.repwise.app.content.learn

data class Article(
    val id: String,
    val title: String,
    val summary: String,
    val minutes: Int,
    val sections: List<Pair<String, String>>,
    val references: List<String>,
)

object Articles {
    val all: List<Article> = listOf(
        Article(
            "progressive_overload", "How progressive overload works", "Why the app only raises weights when you've earned it.", 3,
            listOf(
                "The idea" to "Muscles adapt to the demands you place on them. To keep improving, the demand has to rise over time — more reps, more weight, or more sets.",
                "How Repwise does it" to "Each exercise has a rep range, like 8–12. Add reps session to session at the same weight. Once you reach the top of the range on every set with the planned effort, the weight goes up and you start again near the bottom.",
                "Why not add weight every week?" to "Progress isn't linear. Forcing a jump before you're ready usually costs reps, technique, or both. Letting your performance decide is slower on paper but faster in practice.",
                "When progress stalls" to "Two sessions below the range at the same weight trigger a ~10% reset. Building back from slightly lighter is a reliable way past plateaus.",
            ),
            listOf("ACSM (2026). Resistance training prescription… overview of reviews. Med Sci Sports Exerc."),
        ),
        Article(
            "rir", "What is RIR?", "Reps in reserve: how many more reps you could have done.", 2,
            listOf(
                "Definition" to "RIR stands for reps in reserve. If you finish a set and honestly could have done two more clean reps, that set was 2 RIR. 0 RIR means you couldn't do another rep.",
                "Why it matters" to "Muscle growth improves as sets end closer to failure, while strength gains are similar across a wide range. Most of your sets should end 1–3 reps short of failure.",
                "Getting better at it" to "Beginners usually underestimate how many reps they have left. That's why beginner plans use 2–3 RIR. Your estimates get more accurate the closer you are to failure.",
            ),
            listOf("Robinson ZP et al. (2024). Sports Med 54(9).", "Refalo MC et al. (2023). Sports Med 53(3):649–665."),
        ),
        Article(
            "rest", "How much rest should you take?", "Longer rest lets you lift more on the next set.", 2,
            listOf(
                "The evidence" to "A 2024 meta-analysis found a small growth benefit from resting more than 60 seconds between sets, with little difference beyond about 90 seconds.",
                "Practical ranges" to "Isolation exercises: 60–90 s. Big compound lifts: 2–3 min. Heavy strength sets: 3–4 min.",
                "Short on time?" to "Repwise trims rest toward the low end, or pairs exercises that don't compete (like a press and a row) instead of rushing heavy lifts.",
            ),
            listOf("Singer A et al. (2024). Front Sports Act Living 6:1429789."),
        ),
        Article(
            "choose_weight", "How to choose the right weight", "Pick a load that lands you in the rep range with a few reps to spare.", 2,
            listOf(
                "First session" to "Start light — an empty bar or light dumbbells. Do a set of the target reps. If it felt easy, add weight and repeat. Stop adding when a set leaves the planned reps in reserve. That's your working weight.",
                "After that" to "Repwise remembers what you lifted and suggests next time's weight and reps automatically.",
                "Signs it's too heavy" to "Your technique changes, you can't control the lowering, or you fall below the rep range on the first set.",
            ),
            listOf("ACSM (2026)."),
        ),
        Article(
            "protein", "Why protein matters", "How much you need, and whether supplements are necessary.", 3,
            listOf(
                "How much" to "Gains from resistance training plateau at around 1.6 g of protein per kg of body weight per day; the upper confidence limit is about 2.2 g/kg. In a calorie deficit, higher intakes (about 1.8–2.7 g/kg) help preserve muscle.",
                "Spread it out" to "20–40 g per meal, every 3–4 hours, is a sensible pattern. Total daily intake matters most.",
                "Vegetarian and vegan" to "With protein matched, plant-based diets supported similar muscle gains in trials. Combine sources — dal with rice, soy, paneer or curd if you eat dairy.",
                "Supplements" to "Protein powder is just convenient food. ICMR-NIN's 2024 guidelines discourage relying on protein supplements; food can meet these targets.",
            ),
            listOf("Morton RW et al. (2018). Br J Sports Med 52:376–384.", "Jäger R et al. (2017). JISSN 14:20.", "Hevia-Larraín V et al. (2021). Sports Med 51:1317–1330.", "ICMR-NIN (2024). Dietary Guidelines for Indians."),
        ),
        Article(
            "sleep", "Why sleep matters", "Recovery happens when you rest.", 2,
            listOf(
                "What studies show" to "One night without sleep reduced muscle protein synthesis by about 18% in young adults and shifted hormones toward breakdown.",
                "What to do" to "Aim for a consistent 7–9 hours. On nights you sleep badly, Repwise holds your weights steady rather than pushing progression.",
            ),
            listOf("Lamon S et al. (2021). Physiol Rep 9(1):e14660."),
        ),
        Article(
            "squat_how", "How to perform a squat", "The key positions of a safe, effective squat.", 3,
            listOf(
                "Set up" to "Feet about shoulder-width, toes turned out a little. Brace your trunk like you're about to be pushed.",
                "Descend" to "Sit down between your heels. Knees travel forward and track over your toes. Keep your whole foot on the floor.",
                "Depth" to "Go as deep as you can while keeping a neutral back — usually thighs around parallel or lower.",
                "Stand up" to "Drive through the whole foot so your chest and hips rise together.",
            ),
            listOf("Exercise library: Barbell Back Squat, Goblet Squat."),
        ),
        Article(
            "beginner_mistakes", "Common beginner mistakes", "And the simple fixes.", 3,
            listOf(
                "Program hopping" to "Changing plans every week prevents progressive overload. Stick with a plan for at least 6–8 weeks.",
                "Ego lifting" to "Heavy weights with half reps build less muscle than controlled full reps.",
                "Skipping legs or back" to "Training all major muscles at least twice a week matters more than any single exercise.",
                "Under-eating protein" to "Most beginners eat far less than 1.6 g/kg.",
                "Expecting linear progress" to "Some weeks you'll stall. Consistency over months is what counts — habits take about two months on average to become automatic.",
            ),
            listOf("ACSM (2026).", "Lally P et al. (2010). Eur J Soc Psychol 40(6):998–1009."),
        ),
        Article(
            "build_muscle", "How to build muscle effectively", "The handful of things that actually matter.", 3,
            listOf(
                "Train each muscle twice a week" to "Twice weekly beats once weekly for growth.",
                "Do enough hard sets" to "Around 10 or more hard sets per muscle per week is a well-supported target.",
                "Train close to failure" to "Stop most sets 1–3 reps short of failure.",
                "Progress over time" to "Add reps, then weight.",
                "Eat and sleep" to "Enough protein (~1.6 g/kg), enough calories, and 7–9 hours of sleep.",
            ),
            listOf("Schoenfeld BJ et al. (2016). Sports Med 46:1689–1697.", "Schoenfeld BJ et al. (2017). J Sports Sci.", "Morton RW et al. (2018)."),
        ),
        Article(
            "cardio", "Cardio and lifting together", "Does cardio kill your gains?", 2,
            listOf(
                "Short answer" to "No. A 2022 meta-analysis found concurrent cardio and strength training did not reduce muscle growth or maximal strength. Explosive power may be slightly blunted, especially when both are done in the same session.",
                "How to combine them" to "Do cardio after lifting or on separate days. Cycling interferes least with leg training. WHO recommends 150–300 minutes of moderate activity per week for health.",
            ),
            listOf("Schumann M et al. (2022). Sports Med 52:601–612.", "Bull FC et al. (2020). Br J Sports Med 54:1451–1462."),
        ),
        Article(
            "fat_loss", "Losing fat without losing muscle", "Slow and steady wins.", 3,
            listOf(
                "Rate" to "Losing about 0.5–1% of body weight per week preserves more muscle than faster loss. Repwise defaults to 0.5%.",
                "Keep lifting" to "Resistance training is the signal that tells your body to keep muscle.",
                "Protein up" to "Aim for about 2 g/kg in a deficit.",
                "Watch the trend" to "Daily weight jumps around with water and food. Repwise uses a smoothed trend, not single weigh-ins.",
            ),
            listOf("Garthe I et al. (2011). IJSNEM 21:97–104.", "Helms ER et al. (2014). JISSN 11:20."),
        ),
        Article(
            "myths", "Myths vs evidence", "Clearing up common gym myths.", 3,
            listOf(
                "\"You must train to failure\"" to "Not necessary. ACSM's 2026 review found it doesn't consistently improve outcomes for most adults.",
                "\"Light weights tone, heavy weights bulk\"" to "Muscle growth is similar across a wide range of loads when sets are hard. Heavy loads matter mainly for maximal strength.",
                "\"Cardio kills gains\"" to "Not for muscle size or maximal strength.",
                "\"More protein is always better\"" to "Benefits plateau around 1.6 g/kg for most people in energy balance.",
                "\"Creatine is dangerous\"" to "ISSN reviewed long-term use and found 3–5 g/day safe and effective in healthy people.",
                "\"Fat burners work\"" to "There is no good evidence that over-the-counter fat burners produce meaningful fat loss.",
            ),
            listOf("ACSM (2026).", "Schoenfeld BJ et al. (2017). JSCR 31:3508–3523.", "Kreider RB et al. (2017). JISSN 14:18."),
        ),
    )

    fun get(id: String) = all.firstOrNull { it.id == id }
}
