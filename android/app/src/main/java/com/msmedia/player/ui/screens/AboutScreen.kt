package com.msmedia.player.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.msmedia.player.BuildConfig
import com.msmedia.player.i18n.LocalStrings
import com.msmedia.player.ui.LocalAppActions
import com.msmedia.player.ui.components.AppIcons
import com.msmedia.player.ui.components.GradientHero
import com.msmedia.player.ui.components.PageHeader
import com.msmedia.player.ui.components.ScreenList
import com.msmedia.player.ui.components.SectionTitle
import com.msmedia.player.ui.components.SurfaceCard
import com.msmedia.player.ui.components.Tag
import com.msmedia.player.ui.components.str

private const val ABOUT_APP = "app"
private const val ABOUT_DEVELOPER = "developer"

@Composable
fun AboutScreen(innerPadding: PaddingValues, onBack: (() -> Unit)? = null) {
    val actions = LocalAppActions.current
    var subPage by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = subPage != null) { subPage = null }

    when (subPage) {
        ABOUT_APP -> AboutAppScreen(
            innerPadding = innerPadding,
            onBack = { subPage = null }
        )

        ABOUT_DEVELOPER -> AboutDeveloperScreen(
            innerPadding = innerPadding,
            onBack = { subPage = null }
        )

        else -> AboutHubScreen(
            innerPadding = innerPadding,
            onBack = onBack ?: { actions.navigateBack() },
            onOpenApp = { subPage = ABOUT_APP },
            onOpenDeveloper = { subPage = ABOUT_DEVELOPER }
        )
    }
}

@Composable
private fun AboutHubScreen(
    innerPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenApp: () -> Unit,
    onOpenDeveloper: () -> Unit
) {
    ScreenList(innerPadding) {
        item {
            PageHeader(
                title = str("nav_about"),
                icon = Icons.Default.Info,
                onBack = onBack
            )
        }

        item {
            AboutOptionCard(
                title = str("about_app_title"),
                subtitle = str("about_app_option_desc"),
                icon = AppIcons.PlayArrow,
                accent = MaterialTheme.colorScheme.primary,
                onClick = onOpenApp
            )
        }

        item {
            AboutOptionCard(
                title = str("about_developer_title"),
                subtitle = str("about_developer_option_desc"),
                icon = AppIcons.Headphones,
                accent = MaterialTheme.colorScheme.secondary,
                onClick = onOpenDeveloper
            )
        }
    }
}

@Composable
private fun AboutOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    SurfaceCard(
        onClick = onClick,
        accessibilityLabel = "$title. $subtitle"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accent.copy(alpha = 0.26f),
                                accent.copy(alpha = 0.10f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(27.dp),
                    tint = accent
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun AboutAppScreen(
    innerPadding: PaddingValues,
    onBack: () -> Unit
) {
    val guideSections = listOf(
        "guide_sec_overview_title" to "guide_sec_overview_body",
        "guide_sec_home_title" to "guide_sec_home_body",
        "guide_sec_player_title" to "guide_sec_player_body",
        "guide_sec_options_title" to "guide_sec_options_body",
        "guide_sec_playlists_title" to "guide_sec_playlists_body",
        "guide_sec_history_search_title" to "guide_sec_history_search_body",
        "guide_sec_settings_title" to "guide_sec_settings_body",
        "guide_sec_shortcuts_title" to "guide_sec_shortcuts_body"
    )

    ScreenList(innerPadding) {
        item {
            PageHeader(
                title = str("about_app_title"),
                icon = AppIcons.PlayArrow,
                onBack = onBack
            )
        }

        item {
            GradientHero(
                colors = listOf(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.secondary,
                    MaterialTheme.colorScheme.tertiary
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.95f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            AppIcons.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(36.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            str("app_name"),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            str("version_label", BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(5.dp))
                        Tag(str("free_app"))
                    }
                }
            }
        }

        guideSections.forEach { (titleKey, bodyKey) ->
            item(key = "title_$titleKey") {
                SectionTitle(str(titleKey))
            }
            item(key = "body_$bodyKey") {
                GuideSectionCard(body = str(bodyKey))
            }
        }

        item { SectionTitle(str("license")) }
        item {
            SurfaceCard {
                Text(
                    str("license_body"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Text(
                str("copyright"),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GuideSectionCard(body: String) {
    val lines = body.lines().map(String::trim).filter(String::isNotEmpty)
    SurfaceCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            lines.forEach { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun AboutDeveloperScreen(
    innerPadding: PaddingValues,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isArabic = LocalStrings.current.language == "ar"
    val primaryName = if (isArabic) "محمد مسعد أبو النجا" else "Mohamed Mosad Abu El-Naga"
    val secondaryName = if (isArabic) "Mohamed Mosad Abu El-Naga" else "محمد مسعد أبو النجا"

    ScreenList(innerPadding) {
        item {
            PageHeader(
                title = str("about_developer_title"),
                icon = AppIcons.Headphones,
                onBack = onBack
            )
        }

        item {
            SurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.tertiaryContainer,
                                        MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            AppIcons.Headphones,
                            contentDescription = null,
                            modifier = Modifier.size(32.dp),
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = primaryName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = secondaryName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = str("developer_role"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        item { SectionTitle(str("contact_developer_title")) }

        item {
            SurfaceCard {
                Text(
                    text = str("contact_hint"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ContactButton(
                        icon = AppIcons.Chat,
                        label = str("whatsapp"),
                        container = Color(0xFF075E54),
                        content = Color.White,
                        onClick = { openLink(context, "https://wa.me/201040243045") }
                    )
                    ContactButton(
                        icon = AppIcons.Send,
                        label = str("telegram"),
                        container = Color(0xFF006CA3),
                        content = Color.White,
                        onClick = { openLink(context, "https://t.me/+201040243045") }
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactButton(
    icon: ImageVector,
    label: String,
    container: Color,
    content: Color,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content
        )
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.titleSmall)
    }
}

private fun openLink(context: Context, url: String) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    } catch (_: Throwable) {
    }
}
