package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalLibrary
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.data.model.Novel
import com.example.data.model.NovelStatus
import com.example.localization.AppStrings
import com.example.localization.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalQalamPalette
import com.example.ui.theme.LocalReducedMotion

enum class MainTab(val testTag: String) {
    HOME("nav_home"),
    LIBRARY("nav_library"),
    SAVED("nav_saved"),
    SHOP("nav_shop"),
    PROFILE("nav_profile")
}

private fun MainTab.icons(): Pair<ImageVector, ImageVector> = when (this) {
    MainTab.HOME -> Icons.Filled.Home to Icons.Outlined.Home
    MainTab.LIBRARY -> Icons.Filled.LocalLibrary to Icons.Outlined.LocalLibrary
    MainTab.SAVED -> Icons.Filled.Bookmark to Icons.Outlined.BookmarkBorder
    MainTab.SHOP -> Icons.Filled.Storefront to Icons.Outlined.Storefront
    MainTab.PROFILE -> Icons.Filled.Person to Icons.Outlined.Person
}

private fun MainTab.label(strings: AppStrings): String = when (this) {
    MainTab.HOME -> strings.navHome
    MainTab.LIBRARY -> strings.navLibrary
    MainTab.SAVED -> strings.navSaved
    MainTab.SHOP -> strings.navShop
    MainTab.PROFILE -> strings.navProfile
}

@Composable
fun NovelCoverImage(
    coverUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalQalamPalette.current
    if (coverUrl.isNullOrBlank()) {
        CoverFallbackSurface(modifier = modifier, accent = palette.accent, surface = palette.surfaceElevated)
    } else {
        SubcomposeAsyncImage(
            model = coverUrl,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
            loading = {
                CoverFallbackSurface(modifier = Modifier.fillMaxSize(), accent = palette.accent, surface = palette.surfaceElevated)
            },
            error = {
                CoverFallbackSurface(modifier = Modifier.fillMaxSize(), accent = palette.accent, surface = palette.surfaceElevated)
            }
        )
    }
}

@Composable
private fun CoverFallbackSurface(
    modifier: Modifier,
    accent: Color,
    surface: Color
) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                listOf(surface, accent.copy(alpha = 0.25f))
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.MenuBook,
            contentDescription = null,
            tint = accent.copy(alpha = 0.75f),
            modifier = Modifier.size(34.dp)
        )
    }
}

@Composable
fun StateMessageCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalQalamPalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = palette.surface,
        shape = RoundedCornerShape(22.dp),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(palette.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                GlowPrimaryButton(
                    text = actionLabel,
                    icon = Icons.Filled.Refresh,
                    onClick = onAction
                )
            }
        }
    }
}

@Composable
fun QalamBottomNavBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val palette = LocalQalamPalette.current
    val reducedMotion = LocalReducedMotion.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = palette.surface,
        tonalElevation = 6.dp,
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val (filledIcon, outlinedIcon) = tab.icons()
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) palette.accent else palette.textSecondary,
                    animationSpec = tween(if (reducedMotion) 0 else 220),
                    label = "navTint"
                )
                val indicatorWidth by animateDpAsState(
                    targetValue = if (isSelected) 32.dp else 0.dp,
                    animationSpec = if (reducedMotion) tween(0) else spring(stiffness = Spring.StiffnessMediumLow),
                    label = "navPill"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectTab(tab) }
                        .minimumInteractiveComponentSize()
                        .padding(vertical = 4.dp)
                        .testTag(tab.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(indicatorWidth)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) palette.accent else Color.Transparent)
                    )
                    Spacer(Modifier.height(6.dp))
                    Icon(
                        imageVector = if (isSelected) filledIcon else outlinedIcon,
                        contentDescription = tab.label(strings),
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.label(strings),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = iconTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun QalamNavigationRail(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val palette = LocalQalamPalette.current
    NavigationRail(
        modifier = modifier,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Spacer(Modifier.height(16.dp))
        MainTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            val (filledIcon, outlinedIcon) = tab.icons()
            NavigationRailItem(
                selected = isSelected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag(tab.testTag),
                icon = {
                    Icon(
                        imageVector = if (isSelected) filledIcon else outlinedIcon,
                        contentDescription = tab.label(strings),
                        tint = if (isSelected) palette.accent else palette.textSecondary
                    )
                },
                label = {
                    Text(
                        text = tab.label(strings),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) palette.accent else palette.textSecondary
                    )
                }
            )
        }
    }
}

@Composable
fun CurrencyBadgePill(
    coins: Long,
    diamonds: Long,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val palette = LocalQalamPalette.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        color = palette.surfaceElevated,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                    imageVector = Icons.Filled.MonetizationOn,
                    contentDescription = "Coins",
                    tint = palette.coinGold,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = coins.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(12.dp)
                    .background(palette.divider)
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                    imageVector = Icons.Filled.Diamond,
                    contentDescription = "Diamonds",
                    tint = palette.diamondBlue,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = diamonds.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            }
        }
    }
}

@Composable
fun GlowPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val palette = LocalQalamPalette.current
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.97f else 1f,
        animationSpec = tween(140),
        label = "btnScale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = if (enabled) 14.dp else 0.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = palette.accentGlow,
                spotColor = palette.accentGlow
            )
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) palette.accent else palette.divider)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .minimumInteractiveComponentSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.onAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = palette.onAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FeaturedNovelCard(
    novel: Novel,
    strings: AppStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalQalamPalette.current
    val lang = LocalAppLanguage.current

    Surface(
        modifier = modifier
            .width(304.dp)
            .height(210.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("featured_novel_${novel.id}"),
        shape = RoundedCornerShape(22.dp),
        color = palette.surface
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            NovelCoverImage(
                coverUrl = novel.coverUrl,
                contentDescription = novel.title.get(lang),
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.15f),
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = palette.accent,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = strings.statusFeatured,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = strings.ratingLabel,
                            tint = palette.coinGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = novel.rating.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = novel.genre.get(lang),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.coinGold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = novel.title.get(lang),
                    fontFamily = AmiriFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = novel.author.get(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ContinueReadingCard(
    novel: Novel,
    progress: Float,
    strings: AppStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalQalamPalette.current
    val lang = LocalAppLanguage.current
    val percent = (progress * 100).toInt().coerceIn(5, 100)

    Surface(
        modifier = modifier
            .width(276.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("continue_novel_${novel.id}"),
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NovelCoverImage(
                coverUrl = novel.coverUrl,
                contentDescription = novel.title.get(lang),
                modifier = Modifier
                    .width(64.dp)
                    .height(88.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = novel.title.get(lang),
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = novel.author.get(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                            .clip(CircleShape)
                            .background(palette.accent)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    Text(
                        text = strings.resumeReading,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun NovelVerticalCard(
    novel: Novel,
    progress: Float,
    strings: AppStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalQalamPalette.current
    val lang = LocalAppLanguage.current
    val statusLabel = if (novel.status == NovelStatus.COMPLETED) strings.statusCompleted else strings.statusOngoing

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("novel_card_${novel.id}"),
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        tonalElevation = 2.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(186.dp)
            ) {
                NovelCoverImage(
                    coverUrl = novel.coverUrl,
                    contentDescription = novel.title.get(lang),
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (progress > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(Color.Black.copy(alpha = 0.45f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                                .background(palette.accent)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = novel.genre.get(lang),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = novel.title.get(lang),
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = novel.author.get(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = novel.description.get(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SectionHeaderRow(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null
) {
    val palette = LocalQalamPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = palette.textPrimary
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent
            )
        }
    }
}

@Composable
fun PreviewBannerStrip(
    text: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalQalamPalette.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
        color = palette.accentSoft.copy(alpha = 0.6f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun EmptyNovelsState(
    strings: AppStrings,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    StateMessageCard(
        icon = Icons.Outlined.AutoStories,
        title = strings.emptyNovelsTitle,
        subtitle = strings.emptyNovelsSubtitle,
        actionLabel = strings.retryLabel,
        onAction = onRetry,
        modifier = modifier.testTag("empty_novels_card")
    )
}

@Composable
fun SupabaseErrorState(
    strings: AppStrings,
    isConfigMissing: Boolean,
    errorMessage: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    errorTitle: String? = null
) {
    StateMessageCard(
        icon = Icons.Filled.CloudOff,
        title = when {
            isConfigMissing -> strings.supabaseNotConfiguredTitle
            !errorTitle.isNullOrBlank() -> "${strings.supabaseErrorTitle} — $errorTitle"
            else -> strings.supabaseErrorTitle
        },
        subtitle = if (isConfigMissing && errorMessage.isBlank()) strings.supabaseNotConfiguredBody else errorMessage,
        actionLabel = strings.retryLabel,
        onAction = onRetry,
        modifier = modifier.testTag("supabase_error_card")
    )
}
