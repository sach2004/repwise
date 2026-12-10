package com.repwise.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.repwise.app.core.designsystem.ChoiceChip
import com.repwise.app.core.designsystem.R
import com.repwise.app.core.designsystem.Spacing
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun NumberField(
    label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier,
    suffix: String? = null, error: String? = null, decimal: Boolean = true, imeAction: ImeAction = ImeAction.Next,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { t -> onChange(t.filter { it.isDigit() || (decimal && (it == '.' || it == ',')) }.take(6)) },
        label = { Text(label) },
        suffix = suffix?.let { { Text(it, color = R.colors.textSecondary) } },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number, imeAction = imeAction),
        modifier = modifier.fillMaxWidth(),
        colors = fieldColors(),
        textStyle = R.type.bodyStrong,
        shape = RoundedCornerShape(16.dp),
    )
}

/** Pill-shaped search box with a leading icon and a clear button. */
@Composable
fun SearchField(placeholder: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = R.colors
    TextField(
        value = value, onValueChange = { onChange(it.take(80)) },
        placeholder = { Text(placeholder, color = c.textTertiary) },
        leadingIcon = { Icon(Icons.Outlined.Search, null, tint = c.textSecondary) },
        trailingIcon = if (value.isNotEmpty()) ({ IconButton(onClick = { onChange("") }) { Icon(Icons.Outlined.Close, "Clear search", tint = c.textSecondary) } }) else null,
        singleLine = true, shape = CircleShape, modifier = modifier.fillMaxWidth(), textStyle = R.type.bodyStrong,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = c.surface, unfocusedContainerColor = c.surface,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            cursorColor = c.accent, focusedTextColor = c.textPrimary, unfocusedTextColor = c.textPrimary,
        ),
    )
}

@Composable
fun TextInput(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String? = null) {
    OutlinedTextField(
        value = value, onValueChange = { onChange(it.take(80)) }, label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } }, singleLine = true, modifier = modifier.fillMaxWidth(),
        colors = fieldColors(), textStyle = R.type.bodyStrong, shape = RoundedCornerShape(16.dp),
    )
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = R.colors.textPrimary, unfocusedBorderColor = R.colors.line,
    focusedLabelColor = R.colors.textPrimary, unfocusedLabelColor = R.colors.textSecondary,
    cursorColor = R.colors.accent, focusedContainerColor = R.colors.surface, unfocusedContainerColor = R.colors.surface,
    focusedTextColor = R.colors.textPrimary, unfocusedTextColor = R.colors.textPrimary,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChipGroup(options: List<T>, isSelected: (T) -> Boolean, label: (T) -> String, onToggle: (T) -> Unit, modifier: Modifier = Modifier, sub: ((T) -> String?)? = null) {
    FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        options.forEach { o -> ChoiceChip(label(o), isSelected(o), { onToggle(o) }, sub = sub?.invoke(o)) }
    }
}

object Fmt {
    private val dayFmt = DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    fun kg(v: Double): String = if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v).trimEnd('0').trimEnd('.')
    fun day(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(dayFmt)
    fun dayOfMillis(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate().format(dayFmt)
    fun minuteOfDay(m: Int): String = java.time.LocalTime.of(m / 60, m % 60).format(timeFmt)
    fun int(v: Double) = v.toInt().toString()
    fun weekdayShort(iso: Int) = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")[iso - 1]
    fun clock(seconds: Long): String = if (seconds >= 3600) String.format(Locale.US, "%d:%02d:%02d", seconds / 3600, (seconds % 3600) / 60, seconds % 60) else String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60)
}

fun today(): Long = LocalDate.now().toEpochDay()
