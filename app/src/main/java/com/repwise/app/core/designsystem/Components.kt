package com.repwise.app.core.designsystem

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// -------------------------------------------------------------------------------------------------
// Touch feedback
// -------------------------------------------------------------------------------------------------

/** Haptic ticks for confirmations and value changes. Respects the system haptics setting. */
class Haptics(private val view: View) {
    fun tick() { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    fun confirm() {
        view.performHapticFeedback(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK)
    }
    fun heavy() { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
}

@Composable
fun rememberHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) { Haptics(view) }
}

/**
 * Click with a springy press: the element sinks slightly while pressed and springs back on release.
 * Used instead of ripples across the app so every tap feels physical.
 */
fun Modifier.pressable(
    enabled: Boolean = true,
    scale: Float = 0.965f,
    role: Role = Role.Button,
    haptic: Boolean = false,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed && enabled) scale else 1f, RMotion.press, label = "press")
    val haptics = rememberHaptics()
    this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = source, indication = null, enabled = enabled, role = role) {
            if (haptic) haptics.tick()
            onClick()
        }
}

// -------------------------------------------------------------------------------------------------
// Containers
// -------------------------------------------------------------------------------------------------

@Composable
fun RCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(Spacing.l + 2.dp),
    color: Color = R.colors.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(Spacing.cardRadius)
    Column(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressable(scale = 0.98f, onClick = onClick) else Modifier)
            .clip(shape)
            .background(color)
            .padding(padding),
        content = content,
    )
}

/** Section heading: sentence case, quiet, with an optional trailing action. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = Spacing.xl + 4.dp, bottom = Spacing.s + 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = R.type.overline, color = R.colors.textSecondary, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

// -------------------------------------------------------------------------------------------------
// Buttons
// -------------------------------------------------------------------------------------------------

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    val c = R.colors
    val bg by animateColorAsState(if (enabled) c.accent else c.surfaceAlt, label = "btnBg")
    val fg by animateColorAsState(if (enabled) c.onAccent else c.textTertiary, label = "btnFg")
    val haptics = rememberHaptics()
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.bigTouch + 2.dp)
            .pressable(enabled = enabled, scale = 0.97f) { haptics.confirm(); onClick() }
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = Spacing.xl),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(Spacing.s)) }
        Text(text, style = R.type.headline, color = fg, maxLines = 1)
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null, danger: Boolean = false) {
    val c = R.colors
    val fg = when { !enabled -> c.textTertiary; danger -> c.critical; else -> c.textPrimary }
    Row(
        modifier
            .heightIn(min = Spacing.touch)
            .pressable(enabled = enabled, haptic = true, onClick = onClick)
            .clip(CircleShape)
            .background(c.surfaceAlt)
            .padding(horizontal = Spacing.l + 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(Spacing.s)) }
        Text(text, style = R.type.label, color = fg, maxLines = 1)
    }
}

@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = R.colors.accentInk) {
    Box(
        modifier.heightIn(min = Spacing.touch).pressable(onClick = onClick).padding(horizontal = Spacing.m),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = R.type.label, color = color) }
}

/** Round icon button with a tonal background. */
@Composable
fun IconCircle(
    icon: ImageVector, contentDescription: String?, onClick: () -> Unit, modifier: Modifier = Modifier,
    size: Dp = 44.dp, background: Color = R.colors.surfaceAlt, tint: Color = R.colors.textPrimary, enabled: Boolean = true,
) {
    Box(
        modifier.size(size).pressable(enabled = enabled, scale = 0.9f, haptic = true, onClick = onClick)
            .clip(CircleShape).background(background)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = if (enabled) tint else R.colors.textTertiary, modifier = Modifier.size(size * 0.46f)) }
}

// -------------------------------------------------------------------------------------------------
// Selection
// -------------------------------------------------------------------------------------------------

@Composable
fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, sub: String? = null) {
    val c = R.colors
    val bg by animateColorAsState(if (selected) c.selected else c.surface, RMotionColor, label = "chipBg")
    val fg by animateColorAsState(if (selected) c.onSelected else c.textPrimary, RMotionColor, label = "chipFg")
    val subFg by animateColorAsState(if (selected) c.onSelected.copy(alpha = 0.7f) else c.textSecondary, RMotionColor, label = "chipSub")
    Column(
        modifier
            .heightIn(min = Spacing.touch)
            .pressable(role = Role.Checkbox, haptic = true, onClick = onClick)
            .clip(RoundedCornerShape(if (sub == null) 50 else 18))
            .background(bg)
            .padding(horizontal = Spacing.l + 2.dp, vertical = if (sub == null) Spacing.m else Spacing.m + 2.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text, style = R.type.bodyStrong, color = fg)
        if (sub != null) Text(sub, style = R.type.caption, color = subFg)
    }
}

private val RMotionColor = spring<Color>(stiffness = 900f)

/** Segmented control with a thumb that slides between options. */
@Composable
fun <T> SegmentedControl(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val c = R.colors
    val haptics = rememberHaptics()
    val index = options.indexOf(selected).coerceAtLeast(0)
    BoxWithConstraints(
        modifier.fillMaxWidth().height(46.dp).clip(CircleShape).background(c.surfaceAlt).padding(4.dp),
    ) {
        val w = maxWidth / options.size.coerceAtLeast(1)
        val x by animateDpAsState(w * index, spring(dampingRatio = 0.78f, stiffness = 600f), label = "thumb")
        Box(Modifier.offset(x = x).width(w).fillMaxHeight().clip(CircleShape).background(if (c.isDark) c.surfaceHigh else c.surface))
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEachIndexed { i, o ->
                val sel = i == index
                val fg by animateColorAsState(if (sel) c.textPrimary else c.textSecondary, label = "segFg")
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.RadioButton) {
                            if (!sel) haptics.tick(); onSelect(o)
                        },
                    contentAlignment = Alignment.Center,
                ) { Text(label(o), style = R.type.label, color = fg, maxLines = 1) }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Numbers
// -------------------------------------------------------------------------------------------------

/**
 * Text whose characters roll vertically when they change — up when the value grows, down when it
 * shrinks. Unchanged characters stay still, so a timer only animates the digits that tick.
 */
@Composable
fun RollingText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier, increasing: Boolean = true) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        text.forEachIndexed { i, ch ->
            AnimatedContent(
                targetState = ch,
                transitionSpec = {
                    val dir = if (increasing) 1 else -1
                    (slideInVertically(spring(dampingRatio = 0.8f, stiffness = 500f)) { it * dir } + fadeIn()) togetherWith
                        (slideOutVertically(spring(dampingRatio = 0.8f, stiffness = 500f)) { -it * dir } + fadeOut())
                },
                label = "roll$i",
            ) { c -> Text(c.toString(), style = style, color = color) }
        }
    }
}

/** Remembers whether a numeric value moved up or down since the previous composition. */
@Composable
fun rememberDirection(value: Double): Boolean {
    var last by remember { androidx.compose.runtime.mutableDoubleStateOf(value) }
    var up by remember { androidx.compose.runtime.mutableStateOf(true) }
    if (value != last) { up = value > last; last = value }
    return up
}

@Composable
fun NumberStepper(value: String, onMinus: () -> Unit, onPlus: () -> Unit, modifier: Modifier = Modifier, unit: String? = null, label: String? = null) {
    val c = R.colors
    val numeric = value.replace(',', '.').toDoubleOrNull() ?: 0.0
    val up = rememberDirection(numeric)
    Column(modifier) {
        if (label != null) Text(label, style = R.type.caption, color = c.textSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surfaceAlt).padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconCircle(Icons.Outlined.Remove, "Decrease ${label ?: ""}", onMinus, size = 52.dp, background = if (c.isDark) c.surfaceHigh else c.surface)
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Bottom) {
                RollingText(value, R.type.numberLarge, c.textPrimary, increasing = up)
                if (unit != null) Text(" $unit", style = R.type.label, color = c.textSecondary, modifier = Modifier.padding(bottom = 6.dp))
            }
            IconCircle(Icons.Outlined.Add, "Increase ${label ?: ""}", onPlus, size = 52.dp, background = if (c.isDark) c.surfaceHigh else c.surface)
        }
    }
}

/**
 * Progress ring. Sweeps in with a spring on first show and whenever progress changes; the arc is a
 * sweep gradient that brightens toward its head. Over-target shows a second lap in the caution colour.
 */
@Composable
fun MetricRing(progress: Float, size: Dp, stroke: Dp, color: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit = {}) {
    val track = R.colors.surfaceAlt
    val over = R.colors.caution
    val anim = remember { Animatable(0f) }
    LaunchedEffect(progress) { anim.animateTo(progress.coerceIn(0f, 1.6f), spring(dampingRatio = 0.9f, stiffness = 60f)) }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val sw = stroke.toPx()
            val inset = sw / 2
            val arcSize = Size(this.size.width - sw, this.size.height - sw)
            val tl = Offset(inset, inset)
            drawArc(track, -90f, 360f, false, tl, arcSize, style = Stroke(sw, cap = StrokeCap.Round))
            val p = anim.value
            val main = p.coerceAtMost(1f)
            if (main > 0.002f) {
                rotate(-90f) {
                    val brush = Brush.sweepGradient(
                        0f to color.copy(alpha = 0.55f), (main * 0.999f).coerceAtLeast(0.01f) to color, 1f to color.copy(alpha = 0.55f),
                    )
                    drawArc(brush, 0f, 360f * main, false, tl, arcSize, style = Stroke(sw, cap = StrokeCap.Round))
                }
            }
            if (p > 1f) drawArc(over, -90f, 360f * (p - 1f).coerceAtMost(1f), false, tl, arcSize, style = Stroke(sw * 0.55f, cap = StrokeCap.Round))
        }
        content()
    }
}

@Composable
fun LinearMeter(progress: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(progress) { anim.animateTo(progress.coerceIn(0f, 1f), spring(dampingRatio = 0.85f, stiffness = 120f)) }
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).background(R.colors.surfaceAlt)) {
        Box(Modifier.fillMaxWidth(anim.value).height(height).clip(CircleShape).background(color))
    }
}

@Composable
fun MacroRow(label: String, value: Double, target: Int, color: Color, unit: String = "g", modifier: Modifier = Modifier) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(label, style = R.type.label, color = R.colors.textSecondary, modifier = Modifier.weight(1f))
            Text("${value.toInt()}", style = R.type.bodyStrong, color = R.colors.textPrimary)
            Text(" / $target $unit", style = R.type.caption, color = R.colors.textTertiary)
        }
        Spacer(Modifier.height(6.dp))
        LinearMeter(if (target > 0) (value / target).toFloat() else 0f, color)
    }
}

@Composable
fun StatBlock(value: String, label: String, modifier: Modifier = Modifier, accent: Boolean = false) {
    Column(modifier) {
        Text(value, style = R.type.number, color = if (accent) R.colors.accentInk else R.colors.textPrimary, maxLines = 1)
        Text(label, style = R.type.caption, color = R.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// -------------------------------------------------------------------------------------------------
// Rows, headers, misc
// -------------------------------------------------------------------------------------------------

@Composable
fun ListRow(
    title: String, modifier: Modifier = Modifier, subtitle: String? = null, icon: ImageVector? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null, onClick: (() -> Unit)? = null,
) {
    val c = R.colors
    Row(
        modifier.fillMaxWidth().heightIn(min = 60.dp)
            .then(if (onClick != null) Modifier.pressable(scale = 0.985f, onClick = onClick) else Modifier)
            .padding(vertical = Spacing.s + 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(c.surfaceAlt), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = c.textPrimary, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(Spacing.m + 2.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = R.type.bodyStrong, color = c.textPrimary)
            if (subtitle != null) Text(subtitle, style = R.type.caption, color = c.textSecondary)
        }
        if (trailing != null) trailing() else if (onClick != null) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = c.textTertiary)
    }
}

@Composable
fun Pill(text: String, modifier: Modifier = Modifier, color: Color = R.colors.textSecondary, background: Color = R.colors.surfaceAlt) {
    Box(modifier.clip(CircleShape).background(background).padding(horizontal = 10.dp, vertical = 5.dp)) {
        Text(text, style = R.type.caption, color = color, maxLines = 1)
    }
}

/**
 * Screen header. Top-level screens get a large condensed title; pushed screens get a round back
 * button and a smaller title.
 */
@Composable
fun ScreenHeader(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding()
            .padding(start = if (onBack != null) Spacing.m else Spacing.gutter, end = Spacing.m, top = Spacing.m, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconCircle(Icons.AutoMirrored.Outlined.ArrowBack, "Back", onBack, size = 42.dp)
            Spacer(Modifier.width(Spacing.m))
            Text(title, style = R.type.headline, color = R.colors.textPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else {
            Text(title, style = R.type.display, color = R.colors.textPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        actions()
    }
}

@Composable
fun EmptyState(title: String, body: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Column(modifier.fillMaxWidth().padding(vertical = Spacing.xxl), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = R.type.headline, color = R.colors.textPrimary, textAlign = TextAlign.Center)
        if (body.isNotBlank()) {
            Spacer(Modifier.height(Spacing.s))
            Text(body, style = R.type.body, color = R.colors.textSecondary, textAlign = TextAlign.Center)
        }
        if (action != null) { Spacer(Modifier.height(Spacing.l)); action() }
    }
}

@Composable
fun Divider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(R.colors.line))
}

/** A card that groups rows with hairline separators between them. */
@Composable
fun RowGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    RCard(modifier, padding = PaddingValues(horizontal = Spacing.l, vertical = 2.dp), content = content)
}
