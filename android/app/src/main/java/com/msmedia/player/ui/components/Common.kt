package com.msmedia.player.ui.components

import android.graphics.Color as AndroidColor
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.msmedia.player.data.HistoryItemTypes
import com.msmedia.player.data.Languages
import com.msmedia.player.i18n.LocalStrings
import com.msmedia.player.ui.LocalAppSettings
import com.msmedia.player.ui.theme.MSMediaBrand
import com.msmedia.player.util.TimeFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

@Composable
fun str(key: String, vararg args: Any?): String =
    LocalStrings.current.t(key, *args)

/**
 * Invisible polite live-region node replacing deprecated `View.announceForAccessibility`
 * across Android 6.0 (API 23) through Android 17 (API 37). Passing an incrementing
 * [nonce] ensures repeated announcements with identical text are still spoken.
 */
@Composable
fun AccessibilityLiveRegion(
    text: String,
    nonce: Long = 0L,
    modifier: Modifier = Modifier
) {
    if (text.isBlank()) return
    val payload = if (nonce % 2L == 1L) "$text\u200B" else text
    Box(
        modifier = modifier
            .size(1.dp)
            .alpha(0f)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = payload
            }
    )
}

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
    stateDescription: String? = null,
    onClickLabel: String? = null
): Modifier = clearAndSetSemantics {
    contentDescription = label
    this.role = role
    selected?.let { this.selected = it }
    checked?.let {
        toggleableState = if (it) ToggleableState.On else ToggleableState.Off
    }
    stateDescription?.let { this.stateDescription = it }
    this.onClick(label = onClickLabel) {
        action()
        true
    }
}

@Composable
fun Modifier.msInteractiveBorder(
    interactionSource: MutableInteractionSource,
    shape: Shape = RoundedCornerShape(16.dp),
    selected: Boolean = false,
    enabled: Boolean = true,
    defaultBorderColor: Color = Color.Transparent,
    defaultBorderWidth: androidx.compose.ui.unit.Dp = 1.dp
): Modifier {
    val focused by interactionSource.collectIsFocusedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val focusColor = MSMediaBrand.focusRingColor(LocalAppSettings.current.theme)
    val primaryColor = MaterialTheme.colorScheme.primary
    val borderModifier = when {
        !enabled -> if (defaultBorderColor != Color.Transparent) {
            Modifier.border(defaultBorderWidth, defaultBorderColor.copy(alpha = 0.4f), shape)
        } else Modifier
        focused -> Modifier
            .background(focusColor.copy(alpha = 0.14f), shape)
            .border(3.dp, focusColor, shape)
        hovered -> Modifier
            .background(primaryColor.copy(alpha = 0.08f), shape)
            .border(1.5.dp, primaryColor.copy(alpha = 0.7f), shape)
        selected -> Modifier.border(2.dp, primaryColor, shape)
        defaultBorderColor != Color.Transparent ->
            Modifier.border(defaultBorderWidth, defaultBorderColor, shape)
        else -> Modifier
    }
    return this
        .then(if (!enabled) Modifier.alpha(0.45f) else Modifier)
        .then(borderModifier)
}

@Composable
fun Modifier.accessibleClick(
    label: String,
    action: () -> Unit,
    selected: Boolean? = null,
    role: Role = Role.Button,
    stateDescription: String? = null,
    onClickLabel: String? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    shape: Shape = RoundedCornerShape(14.dp),
    showFocusRing: Boolean = true
): Modifier {
    val indication = LocalIndication.current
    val base = accessibleActionSemantics(
        label = label,
        action = action,
        role = role,
        selected = selected,
        stateDescription = stateDescription,
        onClickLabel = onClickLabel
    )
    val focusMod = if (showFocusRing) {
        Modifier.msInteractiveBorder(
            interactionSource = interactionSource,
            shape = shape,
            selected = selected == true
        )
    } else {
        Modifier
    }
    return this
        .then(focusMod)
        .clickable(
            interactionSource = interactionSource,
            indication = indication,
            onClick = action,
            role = role
        )
        .then(base)
}

@Composable
fun historyItemTypeLabel(itemType: String): String = when (itemType) {
    HistoryItemTypes.VIDEO -> str("history_type_video")
    HistoryItemTypes.FOLDER -> str("history_type_folder")
    HistoryItemTypes.URL -> str("history_type_url")
    HistoryItemTypes.YOUTUBE -> str("history_type_youtube")
    else -> str("history_type_audio")
}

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
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(12.dp))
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
                    style = MaterialTheme.typography.bodySmall,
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
                .width(3.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() }
        )
    }
}

/**
 * Cohesive high-contrast cinema hero banner used by Home, History, and About.
 * Always renders crisp white text over a deep brand gradient (or solid black
 * with white outline in High Contrast mode) so legibility stays WCAG AAA.
 */
@Composable
fun GradientHero(
    modifier: Modifier = Modifier,
    colors: List<Color> = emptyList(),
    contentColor: Color = Color.White,
    content: @Composable ColumnScope.() -> Unit
) {
    val isContrast = LocalAppSettings.current.theme == com.msmedia.player.data.Themes.CONTRAST
    val isDark = com.msmedia.player.ui.theme.isResolvedDarkTheme(LocalAppSettings.current.theme)
    val resolvedColors = when {
        isContrast -> com.msmedia.player.ui.theme.MSMediaBrand.CinemaHeroContrast
        colors.size >= 2 -> colors
        isDark -> com.msmedia.player.ui.theme.MSMediaBrand.CinemaHeroDark
        else -> com.msmedia.player.ui.theme.MSMediaBrand.CinemaHeroLight
    }
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(resolvedColors))
            .then(
                if (isContrast) {
                    Modifier.border(1.5.dp, Color.White, shape)
                } else {
                    Modifier.border(1.dp, Color.White.copy(alpha = 0.12f), shape)
                }
            )
            .padding(18.dp)
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            LocalContentColor provides contentColor
        ) {
            Column(Modifier.fillMaxWidth(), content = content)
        }
    }
}

/**
 * Visual-only bottom sheet drag handle hidden from TalkBack so Material 3's
 * system-locale English "Drag handle" / "Close sheet" string never leaks into
 * Arabic or other non-English app languages. Pair every ModalBottomSheet with
 * [SheetHeaderWithClose] so blind users always have a localized Close button.
 */
@Composable
fun AppBottomSheetDragHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 36.dp, height = 4.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
        )
    }
}

/**
 * Compatibility wrapper around Material 3 [ModalBottomSheet].
 *
 * On Android 7.0+ (API 24–37), renders the standard Material 3 [ModalBottomSheet]
 * with [AppBottomSheetDragHandle]. On Android 6.0 (API 23), Compose Material 3 1.4.0's
 * internal `AnchoredDraggableState.requireOffset()` can throw under R8 release builds
 * when `sheetState.show()` acquires `dragMutex` before `DraggableAnchorsNode.measure`
 * snaps initial anchors; rendering a bottom-anchored Material 3 [Dialog] sheet on API 23
 * prevents that crash while keeping identical appearance, scrim/Back dismissal, and full
 * TalkBack accessibility.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppModalBottomSheet(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            sheetState = sheetState,
            dragHandle = { AppBottomSheetDragHandle() },
            containerColor = MaterialTheme.colorScheme.surface,
            content = content
        )
    } else {
        val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.88f).dp
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .pointerInput(Unit) { detectTapGestures { onDismissRequest() } },
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxHeight)
                        .pointerInput(Unit) { detectTapGestures {} },
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        AppBottomSheetDragHandle()
                        content()
                    }
                }
            }
        }
    }
}

@Composable
fun SheetHeaderWithClose(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        SmallIconButton(
            icon = AppIcons.Close,
            description = str("close"),
            onClick = onDismiss
        )
    }
}

@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    accessibilityLabel: String? = null,
    selected: Boolean = false,
    clearChildrenSemantics: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val clickAction = if (onClick != null) hapticClick(onClick) else null
    val interactionSource = remember { MutableInteractionSource() }
    val hasExplicitLabel = clickAction != null && !accessibilityLabel.isNullOrBlank()
    val cardSemantics = if (hasExplicitLabel) {
        Modifier.semantics(mergeDescendants = true) {
            contentDescription = accessibilityLabel.orEmpty()
            role = Role.Button
            if (selected) this.selected = true
        }
    } else {
        Modifier
    }
    if (clickAction != null) {
        Card(
            onClick = clickAction,
            interactionSource = interactionSource,
            modifier = modifier
                .fillMaxWidth()
                .msInteractiveBorder(
                    interactionSource = interactionSource,
                    shape = shape,
                    selected = selected,
                    defaultBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
                .then(cardSemantics),
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = if (hasExplicitLabel && clearChildrenSemantics) {
                    Modifier.clearAndSetSemantics {}.padding(14.dp)
                } else {
                    Modifier.padding(14.dp)
                },
                content = content
            )
        }
    } else {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = shape
                ),
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(Modifier.padding(14.dp), content = content)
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
    accent: Color? = null,
    badgeText: String? = null,
    badgeAccessibilityLabel: String? = null
) {
    val accentColor = accent ?: MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(18.dp)
    val clickAction = hapticClick(onClick)
    val interactionSource = remember { MutableInteractionSource() }
    val hasSubtitle = !subtitle.isNullOrBlank()
    val hasBadge = !badgeText.isNullOrBlank()
    val accessibleLabel = buildList {
        add(title)
        if (hasBadge) add(badgeAccessibilityLabel ?: badgeText.orEmpty())
        if (hasSubtitle) add(subtitle.orEmpty())
    }.joinToString(". ")
    Card(
        onClick = clickAction,
        interactionSource = interactionSource,
        modifier = modifier
            .heightIn(min = if (hasSubtitle) 114.dp else 98.dp)
            .msInteractiveBorder(
                interactionSource = interactionSource,
                shape = shape,
                defaultBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
            .semantics(mergeDescendants = true) {
                contentDescription = accessibleLabel
                role = Role.Button
            },
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .clearAndSetSemantics {}
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(accentColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = accentColor
                    )
                }
                Spacer(Modifier.weight(1f))
                if (hasBadge) {
                    Surface(
                        color = accentColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = badgeText.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (hasSubtitle) {
                Spacer(Modifier.height(3.dp))
                Text(
                    subtitle.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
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
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .msInteractiveBorder(interactionSource = interactionSource, shape = shape)
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Switch,
                onValueChange = toggle
            )
            .padding(horizontal = 6.dp, vertical = 8.dp),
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
    accessibilityValue: String? = null,
    onClick: () -> Unit
) {
    val largeFont = LocalDensity.current.fontScale >= 1.45f
    val spokenVal = accessibilityValue ?: value
    if (largeFont) {
        SettingRow(
            title = title,
            subtitle = value,
            icon = icon,
            onClick = onClick,
            accessibilityLabel = "$title. $spokenVal"
        )
    } else {
        SettingRow(
            title = title,
            icon = icon,
            onClick = onClick,
            accessibilityLabel = "$title. $spokenVal",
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
            modifier = Modifier.semantics {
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
    onClick: () -> Unit,
    role: Role = Role.Button
) {
    val background = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val content = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    val clickAction = hapticClick(onClick)
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(50)
    Surface(
        shape = shape,
        color = background,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .msInteractiveBorder(
                interactionSource = interactionSource,
                shape = shape,
                selected = selected,
                defaultBorderColor = if (selected) Color.Transparent else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
            )
            .accessibleClick(
                label = label,
                action = clickAction,
                selected = selected,
                role = role,
                interactionSource = interactionSource,
                shape = shape,
                showFocusRing = false
            )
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
    selected: String? = null,
    role: Role = Role.Button
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (label, action) ->
            SelectableChip(label = label, selected = selected == label, onClick = action, role = role)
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
            disabled()
            stateDescription?.let { this.stateDescription = it }
        }
    }
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        shape = CircleShape,
        color = if (primary) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = Modifier
            .size(buttonSize)
            .clip(CircleShape)
            .msInteractiveBorder(
                interactionSource = interactionSource,
                shape = CircleShape,
                enabled = enabled
            )
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                onClick = clickAction,
                role = Role.Button
            )
            .then(semanticsModifier)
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
    stateDescription: String? = null,
    checked: Boolean? = null
) {
    val clickAction = hapticClick(onClick)
    val interactionSource = remember { MutableInteractionSource() }
    IconButton(
        onClick = clickAction,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = Modifier
            .clip(CircleShape)
            .msInteractiveBorder(
                interactionSource = interactionSource,
                shape = CircleShape,
                enabled = enabled
            )
            .semantics {
                contentDescription = description
                role = Role.Button
                stateDescription?.let { this.stateDescription = it }
                checked?.let {
                    toggleableState = if (it) ToggleableState.On else ToggleableState.Off
                }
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
                .size(76.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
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
        title = { Text(title, modifier = Modifier.semantics { heading() }) },
        text = {
            LazyColumn {
                items(options.size) { index ->
                    val option = options[index]
                    val isSelected = option.value == selected
                    val rowInteraction = remember { MutableInteractionSource() }
                    val rowShape = RoundedCornerShape(12.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(rowShape)
                            .msInteractiveBorder(
                                interactionSource = rowInteraction,
                                shape = rowShape,
                                selected = isSelected
                            )
                            .selectable(
                                selected = isSelected,
                                interactionSource = rowInteraction,
                                indication = LocalIndication.current,
                                role = Role.RadioButton,
                                onClick = {
                                    onSelect(option.value)
                                    onDismiss()
                                }
                            )
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            option.label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(str("cancel")) }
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
        title = { Text(title, modifier = Modifier.semantics { heading() }) },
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
                enabled = allowEmpty || value.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(confirmText) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(str("cancel")) }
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
        title = { Text(title, modifier = Modifier.semantics { heading() }) },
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
                modifier = Modifier.heightIn(min = 48.dp),
                colors = if (destructive) {
                    ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.textButtonColors()
                }
            ) { Text(confirmText) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(str("cancel")) }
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
    "#B3FFFFFF", "#80000000", "#B31A237E", "#FF000000"
)

@Composable
fun localizedColorName(hex: String, fallbackIndex: Int? = null): String {
    val normalized = hex.trim().uppercase(Locale.US)
    val key = when (normalized) {
        "#00000000" -> "color_transparent"
        "#FFFFFFFF" -> "color_white"
        "#FFE53935" -> "color_red"
        "#FFFF9800" -> "color_orange"
        "#FFFFEB3B" -> "color_yellow"
        "#FF4CAF50" -> "color_green"
        "#FF00BCD4" -> "color_cyan"
        "#FF2196F3" -> "color_blue"
        "#FF9C27B0" -> "color_purple"
        "#FF000000" -> "color_black"
        "#FFB71C1C" -> "color_dark_red"
        "#FFE65100" -> "color_dark_orange"
        "#FF33691E" -> "color_dark_green"
        "#B3000000" -> "color_dark_semi_black"
        "#99000000" -> "color_semi_black"
        "#80000000" -> "color_light_semi_black"
        "#CCFFFFFF" -> "color_bright_semi_white"
        "#B3FFFFFF" -> "color_semi_white"
        "#B31A237E" -> "color_semi_navy"
        else -> null
    }
    return when {
        key != null -> str(key)
        parseColor(hex).alpha == 0f -> str("color_transparent")
        fallbackIndex != null -> str("color_option", fallbackIndex.toString())
        else -> str("custom")
    }
}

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
        title = { Text(title, modifier = Modifier.semantics { heading() }) },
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
                            val swatchLabel = localizedColorName(hex, fallbackIndex = optionIndex)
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
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(str("cancel")) }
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

/**
 * Centralized 7-language switcher dialog shared by Home and Settings.
 * Applies the selected language immediately (live RTL/LTR update without
 * restarting the application).
 */
@Composable
fun LanguageSwitcherDialog(
    selectedLanguage: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        ChoiceOption(Languages.SYSTEM, str("language_system"))
    ) + Languages.codes.map { code ->
        ChoiceOption(code, Languages.nativeNames[code] ?: code)
    }
    ChoiceDialog(
        title = str("language_switcher_title"),
        options = options,
        selected = selectedLanguage,
        onSelect = onSelect,
        onDismiss = onDismiss
    )
}
