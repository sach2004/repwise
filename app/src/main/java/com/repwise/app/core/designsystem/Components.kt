package com.repwise.app.core.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun RCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, padding: PaddingValues = PaddingValues(Spacing.l), content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(Spacing.cardRadius)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(R.colors.surface)
            .border(BorderStroke(1.dp, R.colors.line), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = Spacing.xl, bottom = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
        Text(text.uppercase(), style = R.type.overline, color = R.colors.textTertiary, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    val c = R.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.bigTouch)
            .clip(RoundedCornerShape(Spacing.controlRadius))
            .background(if (enabled) c.accent else c.surfaceAlt)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.l),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = if (enabled) c.onAccent else c.textTertiary, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(Spacing.s)) }
        Text(text, style = R.type.bodyStrong, color = if (enabled) c.onAccent else c.textTertiary)
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null, danger: Boolean = false) {
    val c = R.colors
    val fg = when { !enabled -> c.textTertiary; danger -> c.critical; else -> c.textPrimary }
    Row(
        modifier
            .heightIn(min = Spacing.touch)
            .clip(RoundedCornerShape(Spacing.controlRadius))
            .border(1.dp, c.line, RoundedCornerShape(Spacing.controlRadius))
            .background(c.surface)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.l),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(Spacing.s)) }
        Text(text, style = R.type.label, color = fg)
    }
}

@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = R.colors.accent) {
    Box(
        modifier.heightIn(min = Spacing.touch).clip(RoundedCornerShape(Spacing.controlRadius))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = Spacing.m),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = R.type.label, color = color) }
}

@Composable
fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, sub: String? = null) {
    val c = R.colors
    val shape = RoundedCornerShape(Spacing.controlRadius)
    Column(
        modifier
            .heightIn(min = Spacing.touch)
            .clip(shape)
            .background(if (selected) c.accentSoft else c.surface)
            .border(1.dp, if (selected) c.accent else c.line, shape)
            .clickable(role = Role.Checkbox, onClick = onClick)
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text, style = R.type.bodyStrong, color = if (selected) c.accent else c.textPrimary)
        if (sub != null) Text(sub, style = R.type.caption, color = c.textSecondary)
    }
}

@Composable
fun <T> SegmentedControl(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val c = R.colors
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(Spacing.controlRadius)).background(c.surfaceAlt).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        options.forEach { o ->
            val sel = o == selected
            Box(
                Modifier.weight(1f).heightIn(min = 42.dp).clip(RoundedCornerShape(8.dp))
                    .background(if (sel) c.surface else Color.Transparent)
                    .clickable(role = Role.RadioButton) { onSelect(o) },
                contentAlignment = Alignment.Center,
            ) { Text(label(o), style = R.type.label, color = if (sel) c.textPrimary else c.textSecondary, maxLines = 1) }
        }
    }
}

@Composable
fun NumberStepper(value: String, onMinus: () -> Unit, onPlus: () -> Unit, modifier: Modifier = Modifier, unit: String? = null, label: String? = null) {
    val c = R.colors
    Column(modifier) {
        if (label != null) Text(label, style = R.type.caption, color = c.textSecondary, modifier = Modifier.padding(bottom = 4.dp))
        Row(
            Modifier.clip(RoundedCornerShape(Spacing.controlRadius)).background(c.surfaceAlt),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onMinus, modifier = Modifier.size(Spacing.bigTouch).semantics { contentDescription = "Decrease ${label ?: ""}" }) {
                Icon(Icons.Outlined.Remove, null, tint = c.textPrimary)
            }
            Text(
                value + (unit?.let { " $it" } ?: ""), style = R.type.number, color = c.textPrimary,
                textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onPlus, modifier = Modifier.size(Spacing.bigTouch).semantics { contentDescription = "Increase ${label ?: ""}" }) {
                Icon(Icons.Outlined.Add, null, tint = c.textPrimary)
            }
        }
    }
}

/** Circular progress ring with a centred label. Progress beyond 1 shows as a full ring in caution colour. */
@Composable
fun MetricRing(progress: Float, size: Dp, stroke: Dp, color: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit = {}) {
    val track = R.colors.surfaceAlt
    val over = R.colors.caution
    val anim by animateFloatAsState(progress.coerceAtLeast(0f), tween(500), label = "ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val sw = stroke.toPx()
            val inset = sw / 2
            val arcSize = Size(this.size.width - sw, this.size.height - sw)
            drawArc(track, -90f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(sw, cap = StrokeCap.Round))
            drawArc(if (anim > 1.05f) over else color, -90f, 360f * anim.coerceAtMost(1f), false, Offset(inset, inset), arcSize, style = Stroke(sw, cap = StrokeCap.Round))
        }
        content()
    }
}

@Composable
fun LinearMeter(progress: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    val anim by animateFloatAsState(progress.coerceIn(0f, 1f), tween(400), label = "meter")
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).background(R.colors.surfaceAlt)) {
        Box(Modifier.fillMaxWidth(anim).height(height).clip(CircleShape).background(color))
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
        Text(value, style = R.type.number, color = if (accent) R.colors.accent else R.colors.textPrimary, maxLines = 1)
        Text(label, style = R.type.caption, color = R.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun ListRow(
    title: String, modifier: Modifier = Modifier, subtitle: String? = null, icon: ImageVector? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null, onClick: (() -> Unit)? = null,
) {
    val c = R.colors
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = c.textSecondary, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(Spacing.l)) }
        Column(Modifier.weight(1f)) {
            Text(title, style = R.type.bodyStrong, color = c.textPrimary)
            if (subtitle != null) Text(subtitle, style = R.type.caption, color = c.textSecondary)
        }
        if (trailing != null) trailing() else if (onClick != null) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = c.textTertiary)
    }
}

@Composable
fun Pill(text: String, modifier: Modifier = Modifier, color: Color = R.colors.textSecondary, background: Color = R.colors.surfaceAlt) {
    Box(modifier.clip(CircleShape).background(background).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Text(text, style = R.type.caption, color = color, maxLines = 1)
    }
}

@Composable
fun ScreenHeader(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = if (onBack != null) 4.dp else Spacing.gutter, end = Spacing.s, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = R.colors.textPrimary) }
        }
        Text(title, style = R.type.title, color = R.colors.textPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        actions()
    }
}

@Composable
fun EmptyState(title: String, body: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Column(modifier.fillMaxWidth().padding(vertical = Spacing.xxl), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = R.type.headline, color = R.colors.textPrimary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(Spacing.s))
        Text(body, style = R.type.body, color = R.colors.textSecondary, textAlign = TextAlign.Center)
        if (action != null) { Spacer(Modifier.height(Spacing.l)); action() }
    }
}

@Composable
fun Divider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(R.colors.line))
}
