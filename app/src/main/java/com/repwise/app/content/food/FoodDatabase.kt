package com.repwise.app.content.food

import com.repwise.app.domain.model.DietType

/** Where a food's numbers come from. Shown on every food so estimates are never mistaken for lab data. */
enum class FoodSource(val label: String, val isEstimate: Boolean) {
    USDA("USDA FoodData Central", false),
    LABEL("Typical pack label", true),
    ESTIMATE("Estimated from a standard recipe", true),
    CUSTOM("Your custom food", false),
}

enum class DietTag { VEGAN, VEGETARIAN, EGG, NON_VEG }

enum class Allergen(val label: String) {
    DAIRY("Dairy"), GLUTEN("Gluten"), NUTS("Tree nuts"), PEANUT("Peanuts"), EGG("Egg"),
    FISH("Fish"), SHELLFISH("Shellfish"), SOY("Soy"),
}

data class Serving(val label: String, val grams: Double)

/** Nutrients are per 100 g (or 100 ml for liquids). */
data class Food(
    val id: String,
    val name: String,
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val fibre: Double,
    val source: FoodSource,
    val diet: DietTag,
    val allergens: Set<Allergen> = emptySet(),
    val servings: List<Serving> = emptyList(),
    val liquid: Boolean = false,
    val aliases: List<String> = emptyList(),
) {
    fun fitsDiet(d: DietType): Boolean = when (d) {
        DietType.NON_VEGETARIAN -> true
        DietType.EGGETARIAN -> diet != DietTag.NON_VEG
        DietType.VEGETARIAN -> diet == DietTag.VEGETARIAN || diet == DietTag.VEGAN
        DietType.VEGAN -> diet == DietTag.VEGAN
    }

    fun scaled(grams: Double): Macros = Macros(kcal * grams / 100, protein * grams / 100, carbs * grams / 100, fat * grams / 100, fibre * grams / 100)
}

data class Macros(val kcal: Double, val protein: Double, val carbs: Double, val fat: Double, val fibre: Double) {
    operator fun plus(o: Macros) = Macros(kcal + o.kcal, protein + o.protein, carbs + o.carbs, fat + o.fat, fibre + o.fibre)
    companion object { val ZERO = Macros(0.0, 0.0, 0.0, 0.0, 0.0) }
}

/** A common Indian plate expressed as built-in foods, so each part stays editable. */
data class MealCombo(val id: String, val name: String, val items: List<Pair<String, Double>>)

object FoodDatabase {
    private val U = FoodSource.USDA
    private val E = FoodSource.ESTIMATE
    private val L = FoodSource.LABEL
    private val VG = DietTag.VEGAN
    private val V = DietTag.VEGETARIAN
    private val EG = DietTag.EGG
    private val NV = DietTag.NON_VEG
    private fun s(vararg p: Pair<String, Double>) = p.map { Serving(it.first, it.second) }
    private val katori = "1 katori (150 g)" to 150.0
    private val plate = "1 plate (250 g)" to 250.0

    val foods: List<Food> = listOf(
        // Grains & breads
        Food("rice_white", "Rice, white, cooked", 130.0, 2.7, 28.2, 0.3, 0.4, U, VG, servings = s("1 cup (160 g)" to 160.0, katori), aliases = listOf("chawal", "basmati")),
        Food("rice_brown", "Rice, brown, cooked", 123.0, 2.7, 25.6, 1.0, 1.6, U, VG, servings = s("1 cup (160 g)" to 160.0, katori)),
        Food("roti", "Roti / chapati (plain)", 299.0, 11.3, 46.4, 7.5, 4.9, U, VG, setOf(Allergen.GLUTEN), s("1 roti (40 g)" to 40.0, "2 roti (80 g)" to 80.0), aliases = listOf("phulka", "chapati")),
        Food("paratha", "Paratha, plain", 326.0, 6.4, 36.0, 17.0, 4.0, E, V, setOf(Allergen.GLUTEN, Allergen.DAIRY), s("1 paratha (80 g)" to 80.0)),
        Food("aloo_paratha", "Aloo paratha", 260.0, 5.5, 34.0, 11.5, 3.5, E, V, setOf(Allergen.GLUTEN, Allergen.DAIRY), s("1 paratha (120 g)" to 120.0)),
        Food("atta", "Whole-wheat flour (atta)", 340.0, 13.2, 72.0, 2.5, 10.7, U, VG, setOf(Allergen.GLUTEN), s("1 tbsp (8 g)" to 8.0)),
        Food("oats", "Oats, rolled (dry)", 379.0, 13.2, 67.7, 6.5, 10.1, U, VG, setOf(Allergen.GLUTEN), s("1/2 cup (40 g)" to 40.0)),
        Food("poha", "Poha (cooked, with vegetables)", 130.0, 2.5, 22.0, 3.5, 1.5, E, VG, servings = s("1 plate (200 g)" to 200.0)),
        Food("upma", "Upma", 140.0, 3.2, 20.0, 5.0, 1.5, E, V, setOf(Allergen.GLUTEN), s("1 plate (200 g)" to 200.0)),
        Food("idli", "Idli", 140.0, 4.5, 29.0, 0.6, 1.5, E, VG, servings = s("1 idli (40 g)" to 40.0, "3 idli (120 g)" to 120.0)),
        Food("dosa", "Dosa, plain", 168.0, 3.9, 29.0, 3.7, 1.2, E, VG, servings = s("1 dosa (90 g)" to 90.0)),
        Food("masala_dosa", "Masala dosa", 165.0, 3.5, 25.0, 5.5, 2.0, E, V, setOf(Allergen.DAIRY), s("1 dosa (180 g)" to 180.0)),
        Food("bread_white", "Bread, white", 265.0, 9.0, 49.0, 3.2, 2.7, U, VG, setOf(Allergen.GLUTEN), s("1 slice (25 g)" to 25.0)),
        Food("bread_ww", "Bread, whole wheat", 252.0, 12.4, 42.7, 3.5, 6.0, U, VG, setOf(Allergen.GLUTEN), s("1 slice (28 g)" to 28.0)),
        Food("pasta", "Pasta, cooked", 158.0, 5.8, 30.9, 0.9, 1.8, U, VG, setOf(Allergen.GLUTEN), s("1 cup (140 g)" to 140.0)),
        Food("khichdi", "Khichdi (moong dal)", 120.0, 4.5, 19.0, 3.0, 2.0, E, V, setOf(Allergen.DAIRY), s(katori, "1 bowl (250 g)" to 250.0)),
        Food("curd_rice", "Curd rice", 110.0, 3.0, 18.0, 2.5, 0.5, E, V, setOf(Allergen.DAIRY), s(katori, "1 bowl (250 g)" to 250.0)),
        Food("veg_biryani", "Veg biryani", 160.0, 4.0, 25.0, 5.0, 2.0, E, V, setOf(Allergen.DAIRY), s(plate)),
        Food("chicken_biryani", "Chicken biryani", 180.0, 9.0, 22.0, 6.0, 1.0, E, NV, setOf(Allergen.DAIRY), s(plate)),

        // Dals & legumes
        Food("dal_tadka", "Dal tadka (toor)", 110.0, 6.0, 14.0, 3.5, 3.0, E, V, setOf(Allergen.DAIRY), s(katori), aliases = listOf("dal", "arhar", "toor")),
        Food("moong_dal", "Moong dal, cooked", 105.0, 7.0, 19.2, 0.4, 7.6, U, VG, servings = s(katori), aliases = listOf("dal")),
        Food("masoor_dal", "Masoor dal (lentils), cooked", 116.0, 9.0, 20.1, 0.4, 7.9, U, VG, servings = s(katori), aliases = listOf("dal", "lentils")),
        Food("rajma", "Rajma curry", 120.0, 6.0, 16.0, 3.5, 5.0, E, VG, servings = s(katori), aliases = listOf("kidney beans")),
        Food("kidney_beans", "Kidney beans, boiled", 127.0, 8.7, 22.8, 0.5, 6.4, U, VG, servings = s("1/2 cup (90 g)" to 90.0)),
        Food("chole", "Chole (chana masala)", 150.0, 6.5, 19.0, 5.5, 5.5, E, VG, servings = s(katori), aliases = listOf("chickpea curry")),
        Food("chickpeas", "Chickpeas, boiled", 164.0, 8.9, 27.4, 2.6, 7.6, U, VG, servings = s("1/2 cup (80 g)" to 80.0), aliases = listOf("chana", "kabuli")),
        Food("sambar", "Sambar", 65.0, 3.0, 9.0, 1.8, 2.2, E, VG, servings = s(katori)),
        Food("sprouts", "Moong sprouts, raw", 30.0, 3.0, 5.9, 0.2, 1.8, U, VG, servings = s("1 cup (100 g)" to 100.0)),
        Food("soya_chunks", "Soya chunks (dry)", 345.0, 52.0, 33.0, 0.5, 13.0, L, VG, setOf(Allergen.SOY), s("30 g dry" to 30.0, "50 g dry" to 50.0), aliases = listOf("nutrela")),
        Food("tofu", "Tofu, firm", 144.0, 17.3, 2.8, 8.7, 2.3, U, VG, setOf(Allergen.SOY), s("100 g" to 100.0)),
        Food("hummus", "Hummus", 166.0, 7.9, 14.3, 9.6, 6.0, U, VG, servings = s("2 tbsp (30 g)" to 30.0)),

        // Dairy
        Food("paneer", "Paneer (full fat)", 265.0, 18.3, 1.2, 20.8, 0.0, L, V, setOf(Allergen.DAIRY), s("50 g" to 50.0, "100 g" to 100.0, "1 cube (25 g)" to 25.0), aliases = listOf("cottage cheese")),
        Food("paneer_butter_masala", "Paneer butter masala", 230.0, 8.0, 9.0, 18.0, 1.5, E, V, setOf(Allergen.DAIRY, Allergen.NUTS), s(katori)),
        Food("palak_paneer", "Palak paneer", 150.0, 7.0, 6.0, 11.0, 2.0, E, V, setOf(Allergen.DAIRY), s(katori)),
        Food("curd", "Curd / dahi (whole milk)", 61.0, 3.5, 4.7, 3.3, 0.0, U, V, setOf(Allergen.DAIRY), s("1 katori (150 g)" to 150.0), aliases = listOf("yogurt", "dahi")),
        Food("curd_lowfat", "Curd, low fat", 63.0, 5.3, 7.0, 1.6, 0.0, U, V, setOf(Allergen.DAIRY), s("1 katori (150 g)" to 150.0)),
        Food("greek_yogurt", "Greek yogurt, plain non-fat", 59.0, 10.2, 3.6, 0.4, 0.0, U, V, setOf(Allergen.DAIRY), s("1 cup (170 g)" to 170.0)),
        Food("milk_whole", "Milk, whole", 61.0, 3.2, 4.8, 3.3, 0.0, U, V, setOf(Allergen.DAIRY), s("1 glass (250 ml)" to 250.0), liquid = true),
        Food("milk_toned", "Milk, toned (3% fat)", 58.0, 3.2, 4.7, 3.0, 0.0, L, V, setOf(Allergen.DAIRY), s("1 glass (250 ml)" to 250.0), liquid = true),
        Food("milk_double_toned", "Milk, double toned (1.5% fat)", 46.0, 3.3, 4.8, 1.5, 0.0, L, V, setOf(Allergen.DAIRY), s("1 glass (250 ml)" to 250.0), liquid = true),
        Food("milk_skim", "Milk, skimmed", 34.0, 3.4, 5.0, 0.1, 0.0, U, V, setOf(Allergen.DAIRY), s("1 glass (250 ml)" to 250.0), liquid = true),
        Food("soy_milk", "Soy milk, unsweetened", 33.0, 2.9, 1.7, 1.6, 0.4, U, VG, setOf(Allergen.SOY), s("1 glass (250 ml)" to 250.0), liquid = true),
        Food("buttermilk", "Buttermilk (chaas)", 20.0, 1.2, 2.0, 0.6, 0.0, E, V, setOf(Allergen.DAIRY), s("1 glass (250 ml)" to 250.0), liquid = true),
        Food("lassi_sweet", "Lassi, sweet", 100.0, 3.0, 15.0, 3.0, 0.0, E, V, setOf(Allergen.DAIRY), s("1 glass (250 ml)" to 250.0), liquid = true),
        Food("cheese_slice", "Cheese slice (processed)", 300.0, 18.0, 6.0, 23.0, 0.0, L, V, setOf(Allergen.DAIRY), s("1 slice (20 g)" to 20.0)),
        Food("ghee", "Ghee", 876.0, 0.3, 0.0, 99.5, 0.0, U, V, setOf(Allergen.DAIRY), s("1 tsp (5 g)" to 5.0, "1 tbsp (14 g)" to 14.0)),
        Food("butter", "Butter", 717.0, 0.9, 0.1, 81.0, 0.0, U, V, setOf(Allergen.DAIRY), s("1 tsp (5 g)" to 5.0)),

        // Eggs, meat, fish
        Food("egg", "Egg, whole, boiled", 155.0, 12.6, 1.1, 10.6, 0.0, U, EG, setOf(Allergen.EGG), s("1 large (50 g)" to 50.0, "2 eggs (100 g)" to 100.0), aliases = listOf("anda")),
        Food("egg_white", "Egg white", 52.0, 10.9, 0.7, 0.2, 0.0, U, EG, setOf(Allergen.EGG), s("1 white (33 g)" to 33.0)),
        Food("omelette", "Omelette (2 eggs, with oil)", 185.0, 11.0, 2.0, 15.0, 0.3, E, EG, setOf(Allergen.EGG), s("2-egg omelette (120 g)" to 120.0)),
        Food("egg_bhurji", "Egg bhurji", 200.0, 12.0, 3.0, 15.0, 0.8, E, EG, setOf(Allergen.EGG), s("1 serving (120 g)" to 120.0)),
        Food("chicken_breast", "Chicken breast, cooked", 165.0, 31.0, 0.0, 3.6, 0.0, U, NV, servings = s("100 g" to 100.0, "150 g" to 150.0)),
        Food("chicken_thigh", "Chicken thigh, skinless, cooked", 179.0, 24.8, 0.0, 8.2, 0.0, U, NV, servings = s("100 g" to 100.0)),
        Food("chicken_curry", "Chicken curry", 150.0, 14.0, 4.0, 8.5, 0.8, E, NV, servings = s(katori)),
        Food("butter_chicken", "Butter chicken", 190.0, 13.0, 5.0, 13.0, 0.8, E, NV, setOf(Allergen.DAIRY, Allergen.NUTS), s(katori)),
        Food("tandoori_chicken", "Tandoori chicken", 150.0, 25.0, 3.0, 4.5, 0.5, E, NV, setOf(Allergen.DAIRY), s("2 pieces (150 g)" to 150.0)),
        Food("mutton_curry", "Mutton curry", 190.0, 15.0, 4.0, 13.0, 0.8, E, NV, servings = s(katori)),
        Food("fish_white", "Fish, white (e.g. cod), cooked", 105.0, 22.8, 0.0, 0.9, 0.0, U, NV, setOf(Allergen.FISH), s("100 g" to 100.0)),
        Food("fish_curry", "Fish curry", 120.0, 13.0, 4.0, 6.0, 0.8, E, NV, setOf(Allergen.FISH), s(katori)),
        Food("salmon", "Salmon, cooked", 206.0, 22.1, 0.0, 12.4, 0.0, U, NV, setOf(Allergen.FISH), s("100 g" to 100.0)),
        Food("prawns", "Prawns, cooked", 99.0, 24.0, 0.2, 0.3, 0.0, U, NV, setOf(Allergen.SHELLFISH), s("100 g" to 100.0)),
        Food("whey", "Whey protein powder (generic)", 400.0, 78.0, 8.0, 6.0, 0.0, L, V, setOf(Allergen.DAIRY), s("1 scoop (30 g)" to 30.0)),

        // Vegetables & sabzi
        Food("aloo_sabzi", "Aloo sabzi", 110.0, 2.0, 15.0, 5.0, 2.0, E, VG, servings = s(katori)),
        Food("mixed_veg", "Mixed vegetable sabzi", 90.0, 2.5, 9.0, 5.0, 3.0, E, VG, servings = s(katori)),
        Food("bhindi", "Bhindi fry", 110.0, 2.5, 9.0, 7.5, 3.5, E, VG, servings = s(katori)),
        Food("salad", "Salad (cucumber, tomato, onion)", 20.0, 0.9, 4.0, 0.2, 1.2, E, VG, servings = s("1 bowl (150 g)" to 150.0)),
        Food("potato", "Potato, boiled", 87.0, 1.9, 20.1, 0.1, 1.8, U, VG, servings = s("1 medium (150 g)" to 150.0)),
        Food("sweet_potato", "Sweet potato, boiled", 76.0, 1.4, 17.7, 0.1, 2.5, U, VG, servings = s("1 medium (130 g)" to 130.0)),
        Food("spinach", "Spinach, cooked", 23.0, 3.0, 3.8, 0.3, 2.4, U, VG, servings = s("1 cup (180 g)" to 180.0), aliases = listOf("palak")),

        // Fruit
        Food("banana", "Banana", 89.0, 1.1, 22.8, 0.3, 2.6, U, VG, servings = s("1 medium (118 g)" to 118.0), aliases = listOf("kela")),
        Food("apple", "Apple", 52.0, 0.3, 13.8, 0.2, 2.4, U, VG, servings = s("1 medium (180 g)" to 180.0)),
        Food("mango", "Mango", 60.0, 0.8, 15.0, 0.4, 1.6, U, VG, servings = s("1 cup sliced (165 g)" to 165.0)),
        Food("orange", "Orange", 47.0, 0.9, 11.8, 0.1, 2.4, U, VG, servings = s("1 medium (130 g)" to 130.0)),
        Food("papaya", "Papaya", 43.0, 0.5, 10.8, 0.3, 1.7, U, VG, servings = s("1 cup (145 g)" to 145.0)),
        Food("grapes", "Grapes", 69.0, 0.7, 18.1, 0.2, 0.9, U, VG, servings = s("1 cup (150 g)" to 150.0)),

        // Nuts, seeds, fats
        Food("peanut_butter", "Peanut butter", 588.0, 25.1, 20.0, 50.4, 6.0, U, VG, setOf(Allergen.PEANUT), s("1 tbsp (16 g)" to 16.0)),
        Food("peanuts", "Peanuts, roasted", 585.0, 24.4, 21.3, 49.7, 8.0, U, VG, setOf(Allergen.PEANUT), s("1 handful (30 g)" to 30.0), aliases = listOf("moongphali")),
        Food("almonds", "Almonds", 579.0, 21.2, 21.6, 49.9, 12.5, U, VG, setOf(Allergen.NUTS), s("10 almonds (12 g)" to 12.0, "1 handful (30 g)" to 30.0), aliases = listOf("badam")),
        Food("cashews", "Cashews", 553.0, 18.2, 30.2, 43.9, 3.3, U, VG, setOf(Allergen.NUTS), s("1 handful (30 g)" to 30.0), aliases = listOf("kaju")),
        Food("makhana", "Makhana (fox nuts), roasted plain", 347.0, 9.7, 76.9, 0.1, 14.5, E, VG, servings = s("1 cup (15 g)" to 15.0)),
        Food("oil", "Cooking oil", 884.0, 0.0, 0.0, 100.0, 0.0, U, VG, servings = s("1 tsp (5 g)" to 5.0, "1 tbsp (14 g)" to 14.0)),

        // Snacks & sweets
        Food("samosa", "Samosa", 290.0, 5.0, 30.0, 17.0, 2.5, E, VG, setOf(Allergen.GLUTEN), s("1 samosa (70 g)" to 70.0)),
        Food("pakora", "Pakora / bhajji", 315.0, 7.0, 28.0, 19.0, 4.0, E, VG, servings = s("4 pieces (80 g)" to 80.0)),
        Food("vada_pav", "Vada pav", 290.0, 6.5, 40.0, 11.5, 3.0, E, VG, setOf(Allergen.GLUTEN), s("1 vada pav (140 g)" to 140.0)),
        Food("pav_bhaji", "Pav bhaji", 150.0, 3.8, 20.0, 6.0, 2.5, E, V, setOf(Allergen.GLUTEN, Allergen.DAIRY), s("1 plate (300 g)" to 300.0)),
        Food("dhokla", "Dhokla", 160.0, 6.5, 26.0, 3.5, 2.0, E, VG, servings = s("4 pieces (100 g)" to 100.0)),
        Food("kachori", "Kachori", 400.0, 7.0, 40.0, 24.0, 3.0, E, VG, setOf(Allergen.GLUTEN), s("1 kachori (60 g)" to 60.0)),
        Food("namkeen", "Namkeen / bhujia", 540.0, 13.0, 45.0, 35.0, 5.0, E, VG, servings = s("1 small bowl (30 g)" to 30.0)),
        Food("biscuit_marie", "Biscuits, Marie-type", 440.0, 7.0, 75.0, 12.0, 2.0, L, V, setOf(Allergen.GLUTEN, Allergen.DAIRY), s("4 biscuits (28 g)" to 28.0)),
        Food("coconut_chutney", "Coconut chutney", 200.0, 2.5, 8.0, 18.0, 4.0, E, VG, servings = s("2 tbsp (40 g)" to 40.0)),
        Food("gulab_jamun", "Gulab jamun", 320.0, 5.0, 50.0, 12.0, 0.5, E, V, setOf(Allergen.DAIRY, Allergen.GLUTEN), s("1 piece (40 g)" to 40.0)),
        Food("rasgulla", "Rasgulla", 186.0, 4.0, 39.0, 1.8, 0.0, E, V, setOf(Allergen.DAIRY), s("1 piece (50 g)" to 50.0)),
        Food("kheer", "Kheer", 140.0, 3.5, 20.0, 5.0, 0.3, E, V, setOf(Allergen.DAIRY, Allergen.NUTS), s("1 katori (150 g)" to 150.0)),
        Food("sugar", "Sugar", 387.0, 0.0, 100.0, 0.0, 0.0, U, VG, servings = s("1 tsp (4 g)" to 4.0)),
        Food("jaggery", "Jaggery (gur)", 383.0, 0.4, 95.0, 0.1, 0.0, E, VG, servings = s("1 piece (10 g)" to 10.0)),
        Food("honey", "Honey", 304.0, 0.3, 82.4, 0.0, 0.2, U, V, servings = s("1 tsp (7 g)" to 7.0)),

        // Drinks
        Food("chai", "Chai (milk + sugar)", 45.0, 1.4, 6.5, 1.5, 0.0, E, V, setOf(Allergen.DAIRY), s("1 cup (150 ml)" to 150.0), liquid = true, aliases = listOf("tea")),
        Food("coffee_milk", "Coffee with milk + sugar", 40.0, 1.3, 5.8, 1.3, 0.0, E, V, setOf(Allergen.DAIRY), s("1 cup (150 ml)" to 150.0), liquid = true),
        Food("coffee_black", "Coffee, black", 2.0, 0.3, 0.0, 0.0, 0.0, U, VG, servings = s("1 cup (240 ml)" to 240.0), liquid = true),
    )

    val combos: List<MealCombo> = listOf(
        MealCombo("combo_dal_chawal", "Dal chawal", listOf("rice_white" to 160.0, "dal_tadka" to 150.0)),
        MealCombo("combo_rajma_chawal", "Rajma chawal", listOf("rice_white" to 160.0, "rajma" to 150.0)),
        MealCombo("combo_roti_dal_sabzi", "2 roti + dal + sabzi", listOf("roti" to 80.0, "dal_tadka" to 150.0, "mixed_veg" to 150.0)),
        MealCombo("combo_idli_sambar", "3 idli + sambar + chutney", listOf("idli" to 120.0, "sambar" to 150.0, "coconut_chutney" to 40.0)),
        MealCombo("combo_chicken_rice", "Chicken curry + rice", listOf("chicken_curry" to 150.0, "rice_white" to 160.0, "salad" to 100.0)),
        MealCombo("combo_paneer_roti", "Paneer sabzi + 2 roti", listOf("palak_paneer" to 150.0, "roti" to 80.0)),
        MealCombo("combo_egg_roti", "Egg bhurji + 2 roti", listOf("egg_bhurji" to 120.0, "roti" to 80.0)),
        MealCombo("combo_chole_rice", "Chole + rice", listOf("chole" to 150.0, "rice_white" to 160.0)),
        MealCombo("combo_oats_milk", "Oats with milk + banana", listOf("oats" to 40.0, "milk_toned" to 200.0, "banana" to 118.0)),
        MealCombo("combo_curd_rice", "Curd rice bowl", listOf("curd_rice" to 250.0)),
    )

    private val byId = foods.associateBy { it.id }
    fun get(id: String): Food? = byId[id]

    /** Ranked search over names and aliases; prefix matches first. */
    fun search(query: String, diet: DietType? = null, extra: List<Food> = emptyList()): List<Food> {
        val q = query.trim().lowercase()
        val pool = (extra + foods).filter { diet == null || it.fitsDiet(diet) }
        if (q.isEmpty()) return pool
        fun rank(f: Food): Int {
            val n = f.name.lowercase()
            return when {
                n.startsWith(q) -> 0
                f.aliases.any { it.startsWith(q) } -> 1
                n.split(' ', ',', '(', '/').any { it.startsWith(q) } -> 2
                n.contains(q) || f.aliases.any { it.contains(q) } -> 3
                else -> 99
            }
        }
        return pool.map { it to rank(it) }.filter { it.second < 99 }.sortedWith(compareBy({ it.second }, { it.first.name })).map { it.first }
    }
}
