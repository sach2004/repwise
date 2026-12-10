package com.repwise.app.ui.nutrition

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.repwise.app.content.food.Food
import com.repwise.app.content.food.FoodDatabase
import com.repwise.app.core.designsystem.*
import com.repwise.app.data.db.FoodLogEntity
import com.repwise.app.domain.model.MealType
import com.repwise.app.domain.model.Validation
import com.repwise.app.domain.nutrition.NutritionOverrides
import com.repwise.app.ui.common.ChipGroup
import com.repwise.app.ui.common.Fmt
import com.repwise.app.ui.common.NumberField
import com.repwise.app.ui.common.TextInput
import com.repwise.app.ui.common.today
import kotlin.math.roundToInt

@Composable
fun NutritionScreen(onAddFood: (String, Long) -> Unit, onTargets: () -> Unit, vm: NutritionViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    var deleting by remember { mutableStateOf<FoodLogEntity?>(null) }
    var savingMeal by remember { mutableStateOf<MealType?>(null) }
    NutritionContent(
        s, onAddFood = onAddFood, onTargets = onTargets, onShiftDay = vm::shiftDay, onAddWater = vm::addWater, onUndoWater = vm::undoWater,
        onItem = { deleting = it }, onSaveMeal = { savingMeal = it },
    )
    deleting?.let { l ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(l.name) },
            text = { Text("${Fmt.int(l.grams)} g, ${l.kcal.roundToInt()} kcal, ${l.protein.roundToInt()} g protein") },
            confirmButton = { TextButton(onClick = { vm.delete(l.id); deleting = null }) { Text("Remove", color = R.colors.critical) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Keep") } },
        )
    }
    savingMeal?.let { meal ->
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { savingMeal = null },
            title = { Text("Save ${meal.label.lowercase()} as a meal") },
            text = { TextInput("Name", name, { name = it }, placeholder = "e.g. Usual breakfast") },
            confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { vm.saveMeal(name, s.meal(meal)); savingMeal = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { savingMeal = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun NutritionContent(
    s: NutritionState,
    onAddFood: (String, Long) -> Unit, onTargets: () -> Unit, onShiftDay: (Int) -> Unit,
    onAddWater: (Int) -> Unit, onUndoWater: () -> Unit, onItem: (FoodLogEntity) -> Unit, onSaveMeal: (MealType) -> Unit,
) {
    val c = R.colors
    Column(Modifier.fillMaxSize().background(c.bg)) {
        ScreenHeader("Food") { IconCircle(Icons.Outlined.Tune, "Targets", onTargets) }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconCircle(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, "Previous day", { onShiftDay(-1) }, size = 38.dp)
                AnimatedContent(s.day, transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally { it / 2 * dir } + fadeIn()) togetherWith (slideOutHorizontally { -it / 2 * dir } + fadeOut())
                }, modifier = Modifier.weight(1f), label = "day") { d ->
                    Text(if (d == today()) "Today" else Fmt.day(d), style = R.type.headline, color = c.textPrimary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
                IconCircle(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Next day", { onShiftDay(1) }, size = 38.dp, enabled = s.day < today())
            }
            Spacer(Modifier.height(Spacing.m))
            s.targets?.let { t ->
                RCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MetricRing((s.kcal / t.calories).toFloat(), 132.dp, 12.dp, c.accent) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${s.kcal.roundToInt()}", style = R.type.numberLarge, color = c.textPrimary)
                                Text("of ${t.calories} kcal", style = R.type.caption, color = c.textSecondary)
                            }
                        }
                        Spacer(Modifier.width(Spacing.l))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                            MacroRow("Protein", s.protein, t.proteinG, c.protein)
                            MacroRow("Carbs", s.carbs, t.carbsG, c.carbs)
                            MacroRow("Fat", s.fat, t.fatG, c.fat)
                        }
                    }
                    Spacer(Modifier.height(Spacing.m))
                    MacroRow("Fibre", s.fibre, t.fibreG, c.fibre)
                    if (s.logs.any { it.estimated }) {
                        Spacer(Modifier.height(Spacing.s))
                        Text("Includes estimated values for some dishes.", style = R.type.caption, color = c.textTertiary)
                    }
                }
                Spacer(Modifier.height(Spacing.m))
                WaterCard(s.water, t.waterMl, onAddWater, onUndoWater)
            }
            MealType.entries.forEach { meal ->
                val items = s.meal(meal)
                SectionLabel(meal.label, trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (items.size >= 2) GhostButton("Save meal", { onSaveMeal(meal) }, color = c.textSecondary)
                        if (items.isNotEmpty()) Text("${items.sumOf { it.kcal }.roundToInt()} kcal", style = R.type.label, color = c.textPrimary)
                    }
                })
                RCard(padding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.xs)) {
                    items.forEach { l ->
                        Row(Modifier.fillMaxWidth().pressable(scale = 0.985f) { onItem(l) }.padding(vertical = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(l.name, style = R.type.bodyStrong, color = c.textPrimary)
                                Text("${Fmt.int(l.grams)} g, P ${l.protein.roundToInt()}, C ${l.carbs.roundToInt()}, F ${l.fat.roundToInt()}" + if (l.estimated) " (est.)" else "", style = R.type.caption, color = c.textSecondary)
                            }
                            Text("${l.kcal.roundToInt()}", style = R.type.number, color = c.textPrimary)
                        }
                        Divider()
                    }
                    Row(Modifier.fillMaxWidth().pressable(scale = 0.985f, haptic = true) { onAddFood(meal.name, s.day) }.padding(vertical = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(28.dp).clip(CircleShape).background(c.surfaceAlt), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Add, null, tint = c.textPrimary, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(Spacing.m))
                        Text("Add food", style = R.type.label, color = c.textPrimary)
                    }
                }
            }
            Spacer(Modifier.height(Spacing.xl))
        }
    }
}

/** Water as a level that rises on a spring when you log a glass. */
@Composable
private fun WaterCard(ml: Int, target: Int, onAdd: (Int) -> Unit, onUndo: () -> Unit) {
    val c = R.colors
    val level = remember { Animatable(0f) }
    LaunchedEffect(ml, target) { level.animateTo((ml / target.toFloat()).coerceIn(0f, 1f), spring(dampingRatio = 0.55f, stiffness = 90f)) }
    RCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = 46.dp, height = 64.dp).clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 16.dp, bottomEnd = 16.dp)).background(c.surfaceAlt)) {
                Canvas(Modifier.fillMaxSize()) {
                    val h = size.height * level.value
                    drawRect(Brush.verticalGradient(listOf(c.water.copy(alpha = 0.75f), c.water), size.height - h, size.height), topLeft = Offset(0f, size.height - h), size = Size(size.width, h))
                }
            }
            Spacer(Modifier.width(Spacing.l))
            Column(Modifier.weight(1f)) {
                Text("Water", style = R.type.label, color = c.textSecondary)
                Row(verticalAlignment = Alignment.Bottom) {
                    RollingText("%,d".format(ml), R.type.numberLarge, c.textPrimary)
                    Text(" / %,d ml".format(target), style = R.type.label, color = c.textTertiary, modifier = Modifier.padding(bottom = 6.dp))
                }
            }
        }
        Spacer(Modifier.height(Spacing.m))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            SecondaryButton("+250 ml", { onAdd(250) }, Modifier.weight(1f))
            SecondaryButton("+500 ml", { onAdd(500) }, Modifier.weight(1f))
            if (ml > 0) SecondaryButton("Undo", onUndo)
        }
    }
}

private enum class FoodTab(val label: String) { SEARCH("Search"), COMBOS("Plates"), SAVED("Saved"), CUSTOM("My foods") }

@Composable
fun FoodSearchScreen(meal: String, epochDay: Long, onBack: () -> Unit, vm: FoodSearchViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val mealType = runCatching { MealType.valueOf(meal) }.getOrDefault(MealType.SNACK)
    var tab by remember { mutableStateOf(FoodTab.SEARCH) }
    var picking by remember { mutableStateOf<Food?>(null) }
    var creating by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }
    val c = R.colors
    Column(Modifier.fillMaxSize().background(c.bg).navigationBarsPadding()) {
        ScreenHeader("Add to ${mealType.label.lowercase()}", onBack = onBack)
        Column(Modifier.padding(horizontal = Spacing.gutter)) {
            SegmentedControl(FoodTab.entries, tab, { it.label }, { tab = it })
            Spacer(Modifier.height(Spacing.s))
            toast?.let { Text(it, style = R.type.caption, color = c.positive, modifier = Modifier.padding(vertical = 4.dp)) }
        }
        when (tab) {
            FoodTab.SEARCH -> Column(Modifier.fillMaxSize()) {
                Column(Modifier.padding(horizontal = Spacing.gutter)) { com.repwise.app.ui.common.SearchField("Dal, roti, paneer, eggs…", s.query, vm::setQuery) }
                LazyColumn(Modifier.fillMaxSize().padding(horizontal = Spacing.gutter)) {
                    if (s.query.isBlank() && s.recent.isNotEmpty()) {
                        item { SectionLabel("Recent") }
                        items(s.recent, key = { "r_" + it.id }) { f -> FoodRow(f) { picking = f } }
                        item { SectionLabel("All foods") }
                    }
                    items(s.results, key = { it.id }) { f -> FoodRow(f) { picking = f } }
                    item {
                        Spacer(Modifier.height(Spacing.m))
                        SecondaryButton("Can't find it? Create a custom food", { creating = true }, Modifier.fillMaxWidth())
                        Text("Values: USDA FoodData Central where available; Indian dishes are recipe-based estimates (marked “est.”). Check pack labels for branded foods.", style = R.type.caption, color = c.textTertiary, modifier = Modifier.padding(vertical = Spacing.m))
                    }
                }
            }
            FoodTab.COMBOS -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = Spacing.gutter)) {
                items(FoodDatabase.combos, key = { it.id }) { combo ->
                    val total = combo.items.mapNotNull { (id, g) -> FoodDatabase.get(id)?.scaled(g) }
                    Row(Modifier.fillMaxWidth().clickable { vm.logCombo(combo.id, mealType, epochDay); toast = "Added ${combo.name}" }.padding(vertical = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(combo.name, style = R.type.bodyStrong, color = c.textPrimary)
                            Text(combo.items.joinToString { (id, g) -> "${FoodDatabase.get(id)?.name ?: id} ${g.roundToInt()} g" }, style = R.type.caption, color = c.textSecondary)
                        }
                        Text("${total.sumOf { it.kcal }.roundToInt()} kcal", style = R.type.label, color = c.textPrimary)
                    }
                    Divider()
                }
                item { Text("Plates are added as separate items so you can adjust or remove any part.", style = R.type.caption, color = c.textTertiary, modifier = Modifier.padding(vertical = Spacing.m)) }
            }
            FoodTab.SAVED -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = Spacing.gutter)) {
                if (s.saved.isEmpty()) item { EmptyState("No saved meals", "Log two or more foods in a meal, then tap “Save meal”.") }
                items(s.saved, key = { it.id }) { m ->
                    val items = vm.mealSummary(m)
                    Row(Modifier.fillMaxWidth().clickable { vm.logSaved(m, mealType, epochDay); toast = "Added ${m.name}" }.padding(vertical = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(m.name, style = R.type.bodyStrong, color = c.textPrimary)
                            Text("${items.size} items · ${items.sumOf { it.kcal }.roundToInt()} kcal · ${items.sumOf { it.protein }.roundToInt()} g protein", style = R.type.caption, color = c.textSecondary)
                        }
                        GhostButton("Delete", { vm.deleteSaved(m.id) }, color = c.critical)
                    }
                    Divider()
                }
            }
            FoodTab.CUSTOM -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = Spacing.gutter)) {
                item { SecondaryButton("Create custom food", { creating = true }, Modifier.fillMaxWidth().padding(vertical = Spacing.s)) }
                items(s.custom, key = { it.id }) { f ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { FoodRow(f) { picking = f } }
                        GhostButton("Delete", { vm.deleteCustom(f) }, color = c.critical)
                    }
                }
            }
        }
    }
    picking?.let { f ->
        QuantitySheet(f, onDismiss = { picking = null }, onAdd = { g -> vm.log(f, g, mealType, epochDay); toast = "Added ${f.name}"; picking = null })
    }
    if (creating) CustomFoodDialog(onDismiss = { creating = false }, onSave = { n, k, p, cb, fa, fi, sl, sg, liq ->
        vm.addCustom(n, k, p, cb, fa, fi, sl, sg, liq) { picking = it }
        creating = false
    })
}

@Composable
private fun FoodRow(f: Food, onClick: () -> Unit) {
    val c = R.colors
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(f.name, style = R.type.bodyStrong, color = c.textPrimary)
            Text(
                "${f.kcal.roundToInt()} kcal · P ${Fmt.kg(f.protein)} per 100 ${if (f.liquid) "ml" else "g"}" + if (f.source.isEstimate) " · est." else "",
                style = R.type.caption, color = c.textSecondary,
            )
        }
        IconCircle(Icons.Outlined.Add, "Add ${f.name}", onClick, size = 34.dp)
    }
}

@Composable
private fun QuantitySheet(f: Food, onDismiss: () -> Unit, onAdd: (Double) -> Unit) {
    val c = R.colors
    var grams by remember(f.id) { mutableStateOf(f.servings.firstOrNull()?.grams?.let { Fmt.kg(it) } ?: "100") }
    val g = Validation.parseDecimal(grams)
    val valid = Validation.isValidGrams(g)
    val m = f.scaled(g ?: 0.0)
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.surface) {
        Column(Modifier.padding(horizontal = Spacing.gutter).navigationBarsPadding()) {
            Text(f.name, style = R.type.headline, color = c.textPrimary)
            Text(f.source.label, style = R.type.caption, color = if (f.source.isEstimate) c.caution else c.textTertiary)
            Spacer(Modifier.height(Spacing.m))
            if (f.servings.isNotEmpty()) {
                ChipGroup(f.servings, { Fmt.kg(it.grams) == grams }, { it.label }, { grams = Fmt.kg(it.grams) })
                Spacer(Modifier.height(Spacing.m))
            }
            NumberField("Amount", grams, { grams = it }, suffix = if (f.liquid) "ml" else "g",
                error = if (!valid && grams.isNotBlank()) "Enter between 1 and 3000" else null)
            Spacer(Modifier.height(Spacing.m))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatBlock("${m.kcal.roundToInt()}", "kcal")
                StatBlock("${Fmt.kg(Math.round(m.protein * 10) / 10.0)} g", "protein", accent = true)
                StatBlock("${m.carbs.roundToInt()} g", "carbs")
                StatBlock("${m.fat.roundToInt()} g", "fat")
            }
            Spacer(Modifier.height(Spacing.l))
            PrimaryButton("Add", { g?.let(onAdd) }, enabled = valid)
            Spacer(Modifier.height(Spacing.l))
        }
    }
}

@Composable
private fun CustomFoodDialog(onDismiss: () -> Unit, onSave: (String, Double, Double, Double, Double, Double, String?, Double?, Boolean) -> Unit) {
    var name by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    var p by remember { mutableStateOf("") }
    var cb by remember { mutableStateOf("") }
    var fa by remember { mutableStateOf("") }
    var fi by remember { mutableStateOf("") }
    var serving by remember { mutableStateOf("") }
    val k = Validation.parseDecimal(kcal); val pv = Validation.parseDecimal(p) ?: 0.0
    val cv = Validation.parseDecimal(cb) ?: 0.0; val fv = Validation.parseDecimal(fa) ?: 0.0; val fiv = Validation.parseDecimal(fi) ?: 0.0
    val sg = Validation.parseDecimal(serving)
    val valid = name.isNotBlank() && k != null && k in 0.0..900.0 && pv in 0.0..100.0 && cv in 0.0..100.0 && fv in 0.0..100.0 && (pv + cv + fv) <= 100.5
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom food (per 100 g)") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                TextInput("Name", name, { name = it })
                NumberField("Calories", kcal, { kcal = it }, suffix = "kcal")
                NumberField("Protein", p, { p = it }, suffix = "g")
                NumberField("Carbs", cb, { cb = it }, suffix = "g")
                NumberField("Fat", fa, { fa = it }, suffix = "g")
                NumberField("Fibre", fi, { fi = it }, suffix = "g")
                NumberField("Serving size (optional)", serving, { serving = it }, suffix = "g")
                Text("Copy the per-100 g values from the pack label.", style = R.type.caption, color = R.colors.textTertiary)
            }
        },
        confirmButton = { TextButton(enabled = valid, onClick = { onSave(name, k ?: 0.0, pv, cv, fv, fiv, sg?.let { "1 serving (${Fmt.kg(it)} g)" }, sg, false) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun TargetsScreen(onBack: () -> Unit, vm: TargetsViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val c = R.colors
    var editing by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(c.bg)) {
        ScreenHeader("Your targets", onBack = onBack)
        val t = s.targets ?: return@Column
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter).navigationBarsPadding()) {
            RCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    StatBlock("${t.calories}", "kcal / day")
                    StatBlock("${t.proteinG} g", "protein", accent = true)
                    StatBlock("${t.carbsG} g", "carbs")
                    StatBlock("${t.fatG} g", "fat")
                }
                Spacer(Modifier.height(Spacing.m))
                Text("Protein range for your goal: ${t.proteinRangeG.first}–${t.proteinRangeG.second} g. About ${t.proteinPerMealG} g per meal across 3–5 meals works well.", style = R.type.caption, color = c.textSecondary)
            }
            s.suggestion?.let { delta ->
                SectionLabel("Based on your weight trend")
                RCard {
                    Text(
                        "Your trend is ${if ((s.weeklyRate ?: 0.0) >= 0) "+" else ""}${Fmt.kg(Math.round((s.weeklyRate ?: 0.0) * 100) / 100.0)} kg/week. To stay on track for your goal, consider ${if (delta > 0) "adding" else "removing"} about ${kotlin.math.abs(delta)} kcal a day.",
                        style = R.type.body, color = c.textPrimary,
                    )
                    Spacer(Modifier.height(Spacing.m))
                    SecondaryButton("Apply ${if (delta > 0) "+" else ""}$delta kcal", { vm.applySuggestion(delta) })
                }
            }
            SectionLabel("How these were calculated")
            RowGroup {
                t.explanation.forEachIndexed { i, line ->
                    if (i > 0) Divider()
                    CalcStep(i + 1, line)
                }
            }
            Text(
                "Sources: Mifflin–St Jeor (Frankenfield 2005), Morton 2018, ISSN 2017, EFSA 2010. More in Learn.",
                style = R.type.caption, color = c.textTertiary, modifier = Modifier.padding(top = Spacing.m, start = 4.dp, end = 4.dp),
            )

            SectionLabel("Adjust manually")
            if (!editing) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    SecondaryButton("Edit targets", { editing = true })
                    if (s.overrides != NutritionOverrides()) SecondaryButton("Reset to calculated", { vm.save(NutritionOverrides()) })
                }
            } else {
                var kcal by remember { mutableStateOf(s.overrides.calories?.toString() ?: "") }
                var protein by remember { mutableStateOf(s.overrides.proteinG?.toString() ?: "") }
                var fat by remember { mutableStateOf(s.overrides.fatG?.toString() ?: "") }
                var water by remember { mutableStateOf(s.overrides.waterMl?.toString() ?: "") }
                NumberField("Calories (blank = calculated)", kcal, { kcal = it }, suffix = "kcal", decimal = false)
                NumberField("Protein", protein, { protein = it }, suffix = "g", decimal = false)
                NumberField("Fat", fat, { fat = it }, suffix = "g", decimal = false)
                NumberField("Water", water, { water = it }, suffix = "ml", decimal = false)
                Text("Calories can't go below ${com.repwise.app.domain.nutrition.NutritionCalculator.floor(s.profile!!)} kcal (your estimated resting needs or a safe minimum).", style = R.type.caption, color = c.textTertiary)
                Spacer(Modifier.height(Spacing.m))
                PrimaryButton("Save", {
                    vm.save(NutritionOverrides(Validation.parseInt(kcal), Validation.parseInt(protein), Validation.parseInt(fat), Validation.parseInt(water)))
                    editing = false
                })
            }
            Spacer(Modifier.height(Spacing.xl))
        }
    }
}

/**
 * One step of the target calculation. The first sentence carries the number and reads first; any
 * caveats after it sit underneath in a quieter style.
 */
@Composable
private fun CalcStep(n: Int, line: String) {
    val c = R.colors
    // Split at the first sentence end (". " followed by a capital), not at abbreviations like "incl.".
    val cut = Regex("""\. (?=[A-Z])""").find(line)?.range?.first
    val lead = (if (cut != null) line.substring(0, cut + 1) else line).trim()
    val rest = cut?.let { line.substring(it + 2).trim() }
    Row(Modifier.fillMaxWidth().padding(vertical = Spacing.m)) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(c.surfaceAlt), contentAlignment = Alignment.Center) {
            Text("$n", style = R.type.caption, color = c.textSecondary)
        }
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text(lead, style = R.type.bodyStrong, color = c.textPrimary)
            if (!rest.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(rest, style = R.type.label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, lineHeight = R.type.label.lineHeight * 1.1f), color = c.textSecondary)
            }
        }
    }
}
