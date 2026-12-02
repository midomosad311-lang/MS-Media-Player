package com.msmedia.player.ui.components

import android.graphics.Color as AndroidColor
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.msmedia.player.i18n.LocalStrings
import com.msmedia.player.ui.LocalAppSettings
import com.msmedia.player.util.TimeFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

@Composable
fun str(key: String, vararg args: Any?): String =
    LocalStrings.current.t(key, *args)

@Composable
fun hapticClick(onClick: () -> Unit): () -> Unit {
    val view = LocalView.current
    val enabled = LocalAppSettings.current.accessibility.haptics
    return remember(view, enabled, onClick) {
        {
            if (enabled) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            onClick()
        }
    }
}

fun Modifier.accessibleActionSemantics(
    label: String,
    action: () -> Unit,
    role: Role = Role.Button,
    selected: Boolean? = null,
    checked: Boolean? = null,
    stateDescription: String? = null
): Modifier = clearAndSetSemantics {
    contentDescription = label
    this.role = role
    selected?.let { this.selected = it }
    checked?.let {
        toggleableState = if (it) ToggleableState.On else ToggleableState.Off
    }
    stateDescription?.let { this.stateDescription = it }
    this.onClick(label = label) {
        action()
        true
    }
}

fun Modifier.accessibleClick(
    label: String,
    action: () -> Unit,
    selected: Boolean? = null,
    role: Role = Role.Button,
    stateDescription: String? = null
): Modifier = accessibleActionSemantics(
    label = label,
    action = action,
    role = role,
    selected = selected,
    stateDescription = stateDescription
).clickable(onClick = action, role = role)

@Composable
private fun hapticToggle(onChange: (Boolean) -> Unit): (Boolean) -> Unit {
    val view = LocalView.current
    val enabled = LocalAppSettings.current.accessibility.haptics
    return remember(view, enabled, onChange) {
        { value ->
            if (enabled) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            onChange(value)
        }
    }
}

/** Integer percentage with the catalogue's percent format, never a raw float. */
@Composable
fun percentLabel(value: Int): String = str("percent_value", value.coerceIn(0, 100))

/** Uses the singular catalogue entry for exactly one item. */
@Composable
fun itemsCountLabel(count: Int): String =
    if (count == 1) str("items_count_one") else str("items_count", count)

@Composable
fun quickSkipLabel(seconds: Int): String {
    val total = seconds.coerceAtLeast(0)
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val remainder = total % 60
    return when {
        hours > 0 && minutes == 0 && remainder == 0 ->
            "$hours ${str("hours_short")}"
        hours > 0 && remainder == 0 ->
            "$hours ${str("hours_short")} $minutes ${str("minutes_short")}"
        hours > 0 ->
            "$hours ${str("hours_short")} $minutes ${str("minutes_short")} $remainder ${str("seconds_short")}"
        minutes == 0 -> "$total ${str("seconds_short")}"
        remainder == 0 -> "$minutes ${str("minutes_short")}"
        else -> "$minutes ${str("minutes_short")} $remainder ${str("seconds_short")}"
    }
}

@Composable
fun spokenSeekDuration(seconds: Int): String {
    val lang = LocalStrings.current.language
    return TimeFormat.spokenDuration(seconds.coerceAtLeast(1).toLong() * 1000L, lang)
}

@Composable
fun rewindStepLabel(seconds: Int): String = str("rewind_by", spokenSeekDuration(seconds))

@Composable
fun forwardStepLabel(seconds: Int): String = str("forward_by", spokenSeekDuration(seconds))

/** 0.1 s precision without a trailing .0, used by every offset / delay label. */
fun formatSecondsShort(milliseconds: Long, signed: Boolean = false): String {
    val seconds = abs(milliseconds) / 1000.0
    val text = if (seconds == floor(seconds)) {
        seconds.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", seconds)
    }
    val sign = when {
        !signed -> ""
        milliseconds > 0L -> "+"
        milliseconds < 0L -> "−"
        else -> ""
    }
    return sign + text
}

@Composable
fun offsetLabel(milliseconds: Long): String =
    "${formatSecondsShort(milliseconds, signed = milliseconds != 0L)} ${str("seconds_short")}"

@Composable
fun ScreenList(innerPadding: PaddingValues, content: LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = innerPadding.calculateTopPadding() + 16.dp,
            bottom = innerPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
fun PageHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            SmallIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                description = str("back"),
                onClick = onBack
            )
            Spacer(Modifier.width(2.dp))
        }
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.secondaryContainer
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        actions()
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(top = 12.dp, start = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() }
        )
    }
}

/**
 * Bright, high contrast hero block used by Home, History, Settings and About.
 * It gives sighted users a strong visual anchor while every child keeps its own
 * text/label so TalkBack users can navigate the very same screen.
 */
@Composable
fun GradientHero(
    modifier: Modifier = Modifier,
    colors: List<Color> = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary
    ),
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(colors))
            .padding(20.dp)
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            LocalContentColor provides contentColor
        ) {
            Column(Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    accessibilityLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    val clickAction = if (onClick != null) hapticClick(onClick) else null
    val actionSemantics = if (clickAction != null && !accessibilityLabel.isNullOrBlank()) {
        Modifier.accessibleActionSemantics(accessibilityLabel, clickAction)
    } else {
        Modifier
    }
    val cardModifier = modifier
        .fillMaxWidth()
        .border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f),
            shape = shape
        )
    if (clickAction != null) {
        Card(
            onClick = clickAction,
            modifier = cardModifier.then(actionSemantics),
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(Modifier.padding(16.dp), content = content)
        }
    } else {
        Card(
            modifier = cardModifier,
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(Modifier.padding(16.dp), content = content)
        }
    }
}

@Composable
fun ActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color? = null
) {
    val accentColor = accent ?: MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(22.dp)
    val clickAction = hapticClick(onClick)
    val hasSubtitle = !subtitle.isNullOrBlank()
    val accessibleLabel = if (hasSubtitle) "$title. $subtitle" else title
    Card(
        modifier = modifier
            .heightIn(min = if (hasSubtitle) 124.dp else 108.dp)
            .border(1.dp, accentColor.copy(alpha = 0.28f), shape)
            .accessibleClick(accessibleLabel, clickAction),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    accentColor.copy(alpha = 0.26f),
                                    accentColor.copy(alpha = 0.10f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        modifier = Modifier.size(25.dp),
                        tint = accentColor
                    )
                }
                Spacer(Modifier.weight(1f))
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (hasSubtitle) {
                Spacer(Modifier.height(4.dp))
                Text(
                    subtitle.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SettingRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    accessibilityLabel: String? = null
) {
    val clickAction = if (onClick != null) hapticClick(onClick) else null
    val rowLabel = accessibilityLabel
        ?: listOfNotNull(title, subtitle?.takeIf(String::isNotBlank)).joinToString(". ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .then(
                if (clickAction != null) {
                    Modifier.accessibleClick(rowLabel, clickAction)
                } else {
                    Modifier
                }
            )
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

@Composable
fun SwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val toggle = hapticToggle(onCheckedChange)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = toggle
            )
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null
        )
    }
}

@Composable
fun ChoiceRow(
    title: String,
    value: String,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    val largeFont = LocalDensity.current.fontScale >= 1.45f
    if (largeFont) {
        SettingRow(
            title = title,
            subtitle = value,
            icon = icon,
            onClick = onClick,
            accessibilityLabel = "$title. $value"
        )
    } else {
        SettingRow(
            title = title,
            icon = icon,
            onClick = onClick,
            accessibilityLabel = "$title. $value",
            trailing = {
                Text(
                    value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        )
    }
}

@Composable
fun LabeledSlider(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {},
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.width(8.dp))
            Text(
                valueLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            onValueChangeFinished = onValueChangeFinished,
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = "$title: $valueLabel"
                progressBarRangeInfo = ProgressBarRangeInfo(value, range, steps)
                setProgress { requestedValue ->
                    val clamped = requestedValue.coerceIn(range.start, range.endInclusive)
                    val adjusted = if (steps > 0) {
                        val stepSize = (range.endInclusive - range.start) / (steps + 1)
                        range.start + ((clamped - range.start) / stepSize).roundToInt() * stepSize
                    } else {
                        clamped
                    }
                    onValueChange(adjusted)
                    onValueChangeFinished?.invoke()
                    true
                }
            }
        )
    }
}

@Composable
fun SelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val background = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val content = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    val clickAction = hapticClick(onClick)
    Surface(
        shape = RoundedCornerShape(50),
        color = background,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .accessibleClick(label, clickAction, selected)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = content
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = content
            )
        }
    }
}

@Composable
fun ChipRow(
    options: List<Pair<String, () -> Unit>>,
    selected: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (label, action) ->
            SelectableChip(label = label, selected = selected == label, onClick = action)
        }
    }
}

@Composable
fun PlaybackIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    primary: Boolean = false,
    stateDescription: String? = null
) {
    val large = LocalAppSettings.current.accessibility.largeControls
    val compactWidth = LocalConfiguration.current.screenWidthDp < 400
    val size = if (primary) {
        if (large && !compactWidth) 70.dp else 60.dp
    } else {
        if (large && !compactWidth) 52.dp else 44.dp
    }
    val buttonSize = if (primary) {
        size
    } else {
        if (large && !compactWidth) 54.dp else 48.dp
    }
    val clickAction = hapticClick(onClick)
    val semanticsModifier = if (enabled) {
        Modifier.accessibleActionSemantics(
            label = description,
            action = clickAction,
            stateDescription = stateDescription
        )
    } else {
        Modifier.clearAndSetSemantics {
            contentDescription = description
            role = Role.Button
            stateDescription?.let { this.stateDescription = it }
        }
    }
    Surface(
        shape = CircleShape,
        color = if (primary) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = Modifier
            .size(buttonSize)
            .then(semanticsModifier)
            .clickable(enabled = enabled, onClick = clickAction, role = Role.Button)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(if (primary) size * 0.55f else size * 0.62f),
                tint = if (primary) MaterialTheme.colorScheme.onPrimary
                else if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
            )
        }
    }
}

@Composable
fun SmallIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    stateDescription: String? = null
) {
    val clickAction = hapticClick(onClick)
    IconButton(
        onClick = clickAction,
        enabled = enabled,
        modifier = Modifier.semantics {
            contentDescription = description
            role = Role.Button
            stateDescription?.let { this.stateDescription = it }
        }
    ) {
        Icon(icon, contentDescription = null)
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    hint: String? = null,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 44.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.secondaryContainer
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(44.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (!hint.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                hint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        if (action != null) {
            Spacer(Modifier.height(18.dp))
            action()
        }
    }
}

data class ChoiceOption<T>(val value: T, val label: String)

@Composable
fun <T> ChoiceDialog(
    title: String,
    options: List<ChoiceOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn {
                items(options.size) { index ->
                    val option = options[index]
                    val isSelected = option.value == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = {
                                    onSelect(option.value)
                                    onDismiss()
                                }
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(option.label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(str("cancel")) }
        }
    )
}

@Composable
fun InputDialog(
    title: String,
    initialValue: String = "",
    label: String,
    confirmText: String = str("ok"),
    keyboardType: KeyboardType = KeyboardType.Text,
    allowEmpty: Boolean = false,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text(label) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value.trim()) },
                enabled = allowEmpty || value.isNotBlank()
            ) { Text(confirmText) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(str("cancel")) }
        }
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String = str("ok"),
    destructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(message)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = if (destructive) {
                    ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.textButtonColors()
                }
            ) { Text(confirmText) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(str("cancel")) }
        }
    )
}

val ColorPalette = listOf(
    "#FFFFFFFF", "#FFE53935", "#FFFF9800", "#FFFFEB3B",
    "#FF4CAF50", "#FF00BCD4", "#FF2196F3", "#FF9C27B0",
    "#FF000000", "#FFB71C1C", "#FFE65100", "#FF33691E"
)

val BackgroundPalette = listOf(
    "#00000000", "#B3000000", "#99000000", "#CCFFFFFF",
    "#B3FFFFFF", "#80000000", "#B31A237E", "#B3000000"
)

fun parseColor(value: String, fallback: Color = Color.White): Color {
    return try {
        Color(AndroidColor.parseColor(value))
    } catch (_: Throwable) {
        fallback
    }
}

fun colorToHex(color: Color): String {
    return String.format(
        "#%02X%02X%02X%02X",
        (color.alpha * 255).toInt().coerceIn(0, 255),
        (color.red * 255).toInt().coerceIn(0, 255),
        (color.green * 255).toInt().coerceIn(0, 255),
        (color.blue * 255).toInt().coerceIn(0, 255)
    )
}

@Composable
fun PaletteDialog(
    title: String,
    selected: String,
    palette: List<String>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                palette.chunked(4).forEachIndexed { rowIndex, row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEachIndexed { colIndex, hex ->
                            val color = parseColor(hex)
                            val isSelected = hex == selected
                            val optionIndex = rowIndex * 4 + colIndex + 1
                            val swatchLabel = if (color.alpha == 0f) {
                                str("color_transparent")
                            } else {
                                str("color_option", optionIndex.toString()) + " ($hex)"
                            }
                            val checkTint = if (color.alpha == 0f) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else if (color.luminance() > 0.5f) {
                                Color.Black
                            } else {
                                Color.White
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(if (color.alpha == 0f) MaterialTheme.colorScheme.surfaceVariant else color)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                                    .semantics { contentDescription = swatchLabel }
                                    .selectable(
                                        selected = isSelected,
                                        role = Role.RadioButton,
                                        onClick = {
                                            onSelect(hex)
                                            onDismiss()
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp),
                                        tint = checkTint
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(str("cancel")) }
        }
    )
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(onClick = onClick, modifier = modifier) { Text(text) }
}

@Composable
fun Tag(text: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
